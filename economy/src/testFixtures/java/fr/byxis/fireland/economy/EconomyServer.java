package fr.byxis.fireland.economy;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.event.RecordingEventPublisher;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuListener;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.core.permission.PermissionNode;
import fr.byxis.fireland.core.persistence.CoreSchema;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.player.PlayerRepository;
import fr.byxis.fireland.core.session.SessionListener;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.economy.bank.BankAccount;
import fr.byxis.fireland.economy.bank.BankAccountRepository;
import fr.byxis.fireland.economy.token.TokenRepository;
import fr.byxis.fireland.economy.token.Tokens;
import fr.byxis.fireland.economy.wallet.MemoryWallet;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.sql.SQLException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.MessageTarget;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * Give the tests of the commands and of the menus a server with its database. This class contains no test.
 */
public final class EconomyServer implements AutoCloseable
{
    private final ServerMock m_server = MockBukkit.mock();
    private final Plugin m_plugin = MockBukkit.createMockPlugin();
    private final EconomyDatabase m_database;
    private final RecordingEventPublisher m_events = new RecordingEventPublisher();
    private final CommandDispatcher<CommandSourceStack> m_commands = new CommandDispatcher<>();
    private final Messages m_messages = TestMessages.create();
    private final PlayerDirectory m_players;
    private final Tokens m_tokens;
    private final Background m_background = new Background(Runnable::run, Runnable::run, logger());
    private final MemoryWallet m_wallet = new MemoryWallet();
    private final Sessions m_sessions = new Sessions(m_events, logger());
    private final SessionStore<BankAccount> m_accounts;
    private final SessionListener m_listener;

    /**
     * Start the server.
     *
     * @throws SQLException if the database cannot be created
     */
    public EconomyServer() throws SQLException
    {
        this.m_database = new EconomyDatabase();
        CoreSchema.migrate(new MigrationRunner(m_database.get(), logger()));
        this.m_players = new PlayerDirectory(new PlayerRepository(m_database.get()));
        this.m_tokens = new Tokens(new TokenRepository(m_database.get(), Clock.systemUTC()), m_background,
                m_events, logger());
        this.m_accounts = m_sessions.add(new BankAccountRepository(m_database.get()));
        this.m_listener = new SessionListener(m_sessions, m_messages, logger());
        m_server.getPluginManager().registerEvents(new MenuListener(Runnable::run, player -> false), m_plugin);
    }

    /**
     * Get the server.
     *
     * @return the server
     */
    public ServerMock get()
    {
        return m_server;
    }

    /**
     * Get the plugin that owns the listeners.
     *
     * @return the plugin
     */
    public Plugin plugin()
    {
        return m_plugin;
    }

    /**
     * Get the database.
     *
     * @return the database
     */
    public EconomyDatabase database()
    {
        return m_database;
    }

    /**
     * Get the published events.
     *
     * @return the recorder
     */
    public RecordingEventPublisher events()
    {
        return m_events;
    }

    /**
     * Get texts that are only their path.
     *
     * @return the texts
     */
    public Messages messages()
    {
        return m_messages;
    }

    /**
     * Get the known players.
     *
     * @return the directory
     */
    public PlayerDirectory players()
    {
        return m_players;
    }

    /**
     * Get tokens that answer at once.
     *
     * @return the tokens
     */
    public Tokens tokens()
    {
        return m_tokens;
    }

    /**
     * Get what runs the tasks of the database, here at once.
     *
     * @return the runner
     */
    public Background background()
    {
        return m_background;
    }

    /**
     * Get the pocket money.
     *
     * @return the wallet
     */
    public MemoryWallet wallet()
    {
        return m_wallet;
    }

    /**
     * Get the data of the connected players, to add the one of another module before the first player joins.
     *
     * @return the sessions
     */
    public Sessions sessions()
    {
        return m_sessions;
    }

    /**
     * Get the bank accounts of the connected players.
     *
     * @return the accounts
     */
    public SessionStore<BankAccount> accounts()
    {
        return m_accounts;
    }

    /**
     * Get the logger of the tests.
     *
     * @return the logger
     */
    public static Logger logger()
    {
        return Logger.getLogger("test");
    }

    /**
     * Connect a player.
     *
     * @param _name the name
     * @return the player
     */
    public PlayerMock join(String _name)
    {
        return join(new PlayerMock(m_server, _name));
    }

    /**
     * Connect a player that a test prepared.
     *
     * @param _player the player
     * @param <T>     the class of the player
     * @return the same player
     */
    public <T extends PlayerMock> T join(T _player)
    {
        m_server.addPlayer(_player);
        String name = _player.getName();
        m_players.register(_player.getUniqueId(), name);
        m_tokens.connect(_player.getUniqueId());
        InetAddress address = InetAddress.getLoopbackAddress();
        m_listener.onPreLogin(new AsyncPlayerPreLoginEvent(name, address, address, _player.getUniqueId(), false,
                m_server.createProfile(_player.getUniqueId(), name), "localhost", null));
        m_listener.onJoin(new PlayerJoinEvent(_player, Component.empty()));
        return _player;
    }

    /**
     * Give permissions to a player.
     *
     * @param _player      the player
     * @param _permissions the permissions
     */
    public void allow(PlayerMock _player, PermissionNode... _permissions)
    {
        for (PermissionNode permission : _permissions)
        {
            _player.addAttachment(m_plugin, permission.path(), true);
        }
    }

    /**
     * Create what the commands share.
     *
     * @return the support
     */
    public CommandSupport commandSupport()
    {
        return new CommandSupport(m_messages, m_players);
    }

    /**
     * Add a command.
     *
     * @param _command the command
     */
    public void register(CommandProvider _command)
    {
        m_commands.getRoot().addChild(_command.build());
    }

    /**
     * Type a command.
     *
     * @param _sender  who types it
     * @param _command the command, without slash
     * @return the messages received by the sender, without prefix
     * @throws CommandSyntaxException if the command does not exist for this sender
     */
    public List<String> run(CommandSender _sender, String _command) throws CommandSyntaxException
    {
        m_commands.execute(_command, (CommandSourceStack) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {CommandSourceStack.class}, (proxy, method, arguments) -> _sender));
        return read((MessageTarget) _sender);
    }

    /**
     * Read the messages that were received since the last call.
     *
     * @param _reader who received them
     * @return the messages, without prefix
     */
    public static List<String> read(MessageTarget _reader)
    {
        List<String> received = new ArrayList<>();
        for (Component message = _reader.nextComponentMessage(); message != null;
                message = _reader.nextComponentMessage())
        {
            received.add(plain(message).replaceFirst("^prefix", ""));
        }
        return received;
    }

    /**
     * Click in the open menu.
     *
     * @param _player the player
     * @param _slot   the place
     * @param _type   the kind of click
     */
    public static void click(PlayerMock _player, int _slot, ClickType _type)
    {
        _player.simulateInventoryClick(_player.getOpenInventory(), _type, _slot);
    }

    /**
     * Tell whether a menu of the plugin is open.
     *
     * @param _player the player
     * @return true if the player looks at a menu
     */
    public static boolean hasMenu(PlayerMock _player)
    {
        Inventory top = _player.getOpenInventory().getTopInventory();
        return top != null && top.getHolder() instanceof Menu;
    }

    /**
     * Read the name and the lines of an icon of the open inventory.
     *
     * @param _player the player
     * @param _slot   the place
     * @return the texts, or an empty list without icon
     */
    public static List<String> icon(PlayerMock _player, int _slot)
    {
        ItemStack icon = _player.getOpenInventory().getTopInventory().getItem(_slot);
        if (icon == null || icon.isEmpty())
        {
            return List.of();
        }
        List<String> texts = new ArrayList<>();
        texts.add(plain(icon.getItemMeta().displayName()));
        if (icon.getItemMeta().hasLore())
        {
            icon.getItemMeta().lore().forEach(line -> texts.add(plain(line)));
        }
        return texts;
    }

    /**
     * Count the icons of a kind in the open inventory.
     *
     * @param _player the player
     * @param _name   the name of the icons
     * @return how many there are
     */
    public static long countIcons(PlayerMock _player, String _name)
    {
        Inventory inventory = _player.getOpenInventory().getTopInventory();
        return IntStream.range(0, inventory.getSize()).mapToObj(slot -> icon(_player, slot))
                .filter(texts -> !texts.isEmpty() && texts.getFirst().equals(_name)).count();
    }

    private static String plain(Component _text)
    {
        return PlainTextComponentSerializer.plainText().serialize(_text);
    }

    @Override
    public void close()
    {
        m_sessions.close();
        m_database.close();
        MockBukkit.unmock();
    }
}
