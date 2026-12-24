package fr.byxis.fireland.hub;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.config.ConfigurationFile;
import fr.byxis.fireland.core.message.Languages;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.hub.chat.MentionListener;
import fr.byxis.fireland.hub.language.LanguageCommand;
import fr.byxis.fireland.hub.player.HubPlayer;
import fr.byxis.fireland.hub.player.HubPlayerRepository;
import fr.byxis.fireland.hub.restart.PlannedRestart;
import fr.byxis.fireland.hub.restart.RestartCommand;
import fr.byxis.fireland.hub.restart.RestartSettings;
import fr.byxis.fireland.hub.staff.ElytraBoost;
import fr.byxis.fireland.hub.staff.FlySpeedCommand;
import fr.byxis.fireland.hub.staff.RenameCommand;
import fr.byxis.fireland.hub.staff.StackCommand;
import fr.byxis.fireland.hub.staff.VisionCommand;
import fr.byxis.fireland.items.ItemCatalog;
import java.time.InstantSource;
import java.util.List;
import org.bukkit.Server;
import org.bukkit.plugin.Plugin;

/**
 * What touches every module, or belongs to none of them. This is the only class that the plugin has to know: it creates
 * the others. For now it holds the choice of the
 * language, the mentions of the chat, the planned restart and the commands of the staff. The other parts of the RFC follow, one at a time.
 */
public class HubModule
{
    private static final String FILE = "hub.yml";
    private static final long TICKS_PER_SECOND = 20;

    private final Plugin m_plugin;
    private final CommandSupport m_support;
    private final ItemCatalog m_items;
    private final SessionStore<HubPlayer> m_players;
    private final PlannedRestart m_restart;

    /**
     * Create the module. Call it before the first player joins.
     *
     * @param _plugin    the plugin that owns the listeners and the tasks
     * @param _database  the database, with the tables of {@link HubSchema}
     * @param _messages  the texts
     * @param _languages the language of each player, which follows the choices made here
     * @param _players   every known player
     * @param _sessions  the data of the connected players
     * @param _items     the items of the game
     * @throws IllegalStateException if the file of the module has a mistake
     */
    public HubModule(Plugin _plugin, Database _database, Messages _messages, Languages _languages,
                     PlayerDirectory _players, Sessions _sessions, ItemCatalog _items)
    {
        this.m_plugin = _plugin;
        this.m_support = new CommandSupport(_messages, _players);
        this.m_items = _items;
        this.m_players = _sessions.add(new HubPlayerRepository(_database));
        _languages.follow(player -> m_players.find(player).flatMap(HubPlayer::language));
        RestartSettings settings = RestartSettings.from(
                ConfigurationFile.load(_plugin.getDataPath(), FILE, HubModule.class.getClassLoader()));
        this.m_restart = new PlannedRestart(_plugin.getServer(), _plugin.getServer()::restart, _messages, settings,
                InstantSource.system());
    }

    /**
     * Start the listeners and the tasks.
     */
    public void start()
    {
        Server server = m_plugin.getServer();
        server.getPluginManager().registerEvents(new MentionListener(server), m_plugin);
        server.getScheduler().runTaskTimer(m_plugin, m_restart::run, TICKS_PER_SECOND, TICKS_PER_SECOND);
        ElytraBoost boost = new ElytraBoost();
        server.getScheduler().runTaskTimer(m_plugin, () -> boost.run(server.getOnlinePlayers()), 1, 1);
    }

    /**
     * Get the commands of the module.
     *
     * @return the commands, to register
     */
    public List<CommandProvider> commands()
    {
        return List.of(new RestartCommand(m_restart, m_support.messages()), new VisionCommand(m_support),
                new FlySpeedCommand(m_support), new RenameCommand(m_support, m_items), new StackCommand(m_support),
                new LanguageCommand(m_support, m_players));
    }
}
