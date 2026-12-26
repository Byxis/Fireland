package fr.byxis.fireland.nest;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.economy.token.Tokens;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.nest.command.NestCommand;
import fr.byxis.fireland.nest.entry.Doorway;
import fr.byxis.fireland.nest.entry.EntryMessages;
import fr.byxis.fireland.nest.entry.EntryRules;
import fr.byxis.fireland.nest.entry.NestFrames;
import fr.byxis.fireland.nest.expedition.Exits;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.expedition.GroupMessages;
import fr.byxis.fireland.nest.expedition.NestWorld;
import fr.byxis.fireland.nest.expedition.Revivals;
import fr.byxis.fireland.nest.file.NestEditor;
import fr.byxis.fireland.nest.file.NestFiles;
import fr.byxis.fireland.nest.file.NestInstaller;
import fr.byxis.fireland.nest.file.NestReader;
import fr.byxis.fireland.nest.file.NestSettings;
import fr.byxis.fireland.nest.file.Nests;
import fr.byxis.fireland.nest.listener.ChestListener;
import fr.byxis.fireland.nest.listener.FrameListener;
import fr.byxis.fireland.nest.listener.KeyListener;
import fr.byxis.fireland.nest.listener.PresenceListener;
import fr.byxis.fireland.nest.menu.CalendarMenu;
import fr.byxis.fireland.nest.menu.DifficultyMenu;
import fr.byxis.fireland.nest.menu.InviteMenu;
import fr.byxis.fireland.nest.menu.NestMenu;
import fr.byxis.fireland.nest.reward.CompletionRepository;
import fr.byxis.fireland.nest.reward.Completions;
import fr.byxis.fireland.nest.reward.Pets;
import fr.byxis.fireland.nest.reward.Rewards;
import fr.byxis.fireland.nest.wave.MissingMonsters;
import fr.byxis.fireland.nest.wave.Monsters;
import fr.byxis.fireland.nest.wave.MythicMonsters;
import fr.byxis.fireland.nest.wave.WaveListener;
import fr.byxis.fireland.nest.wave.WaveSpawner;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/**
 * The nests, which the players call "essaims". This is the only class that the plugin has to know: it creates the others.
 */
public class NestModule
{
    private static final long TICKS_PER_SECOND = 20;
    private static final String MYTHIC_MOBS = "MythicMobs";
    private static final String PHAT_LOOTS = "PhatLoots";
    private static final String LEGACY_FILE = "essaim.yml";

    private final Plugin m_plugin;
    private final Clock m_clock = Clock.systemUTC();
    private final NestSettings m_settings;
    private final NestWorld m_world;
    private final WaveSpawner m_waves;
    private final Exits m_exits;
    private final ExpeditionService m_expeditions;
    private final CalendarMenu m_calendar;
    private final NestStatuses m_statuses;
    private final CommandProvider m_command;
    private final List<Listener> m_listeners;
    private final NestFrames m_frames;

    /**
     * Read the files and create the module. Call it before the first player joins.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _database the database, with the tables of {@link NestSchema}
     * @param _messages the texts
     * @param _players  every known player
     * @param _sessions the data of the connected players
     * @param _tokens   the tokens of the rewards
     * @param _items    the keys, the trophies and the items of the conditions
     * @param _travels  the teleports of the whole plugin
     * @param _links    what the other modules know
     * @throws IllegalArgumentException if the settings have a mistake
     */
    public NestModule(Plugin _plugin, Database _database, Messages _messages, PlayerDirectory _players, Sessions _sessions,
            Tokens _tokens, ItemCatalog _items, Travels _travels, NestLinks _links)
    {
        this.m_plugin = _plugin;
        Server server = _plugin.getServer();
        Logger logger = _plugin.getLogger();
        this.m_settings = NestSettings.read(Objects.requireNonNull(_plugin.getConfig().getConfigurationSection("nest"),
                "The part nest of config.yml is missing"));
        this.m_world = new NestWorld(m_settings.world());

        boolean hasMonsters = server.getPluginManager().isPluginEnabled(MYTHIC_MOBS);
        NestFiles files = new NestFiles(installFiles(_plugin),
                new NestReader(_items::contains, type -> !hasMonsters || MythicMonsters.exists(type)));
        Nests nests = new Nests(files, logger);
        Monsters monsters = hasMonsters ? new MythicMonsters(m_settings.world()) : new MissingMonsters();
        this.m_waves = new WaveSpawner(m_settings.sizes(), monsters,
                line -> server.dispatchCommand(server.getConsoleSender(), line), logger);

        SessionStore<Completions> completions = _sessions.add(new CompletionRepository(_database));
        Pets pets = new Pets(_plugin, completions);
        Rewards rewards = new Rewards(completions, pets, _tokens, _items, _links, m_settings, logger);
        this.m_exits = new Exits(_links.respawnOf(), _links.protections(), logger);
        this.m_expeditions = new ExpeditionService(m_settings, m_world, m_waves, rewards, m_exits,
                new Revivals(_plugin, m_settings.revivalPermission()), new GroupMessages(_messages),
                server.getPluginManager()::callEvent, _links.isBloodMoon(), m_clock);

        EntryMessages refusals = new EntryMessages(_messages, _items);
        EntryRules rules = new EntryRules(m_settings.cooldown());
        Doorway doorway = new Doorway(m_expeditions, rules, m_world, _travels, rewards,
                _items, _links, refusals, m_clock);
        NestMenu menu = new NestMenu(m_expeditions, new InviteMenu(doorway, _links, _players, _messages),
                new DifficultyMenu(m_expeditions, m_settings, _links, refusals, _messages), refusals, _messages);
        this.m_calendar = new CalendarMenu(nests, m_expeditions, rewards, m_settings, _messages, m_clock);
        this.m_statuses = new NestStatuses(nests, m_expeditions, rewards, rules, m_settings.rewardDelay(), m_clock);

        this.m_frames = new NestFrames(_plugin);
        this.m_command = new NestCommand(new CommandSupport(_messages, _players), nests, new NestEditor(files, nests),
                m_expeditions, m_waves, m_world, doorway, refusals, m_frames, logger);
        this.m_listeners = List.of(new PresenceListener(m_expeditions, m_world, _links),
                new FrameListener(m_frames, nests, m_expeditions, doorway, menu, refusals),
                new KeyListener(m_expeditions, m_world, _items), new WaveListener(m_waves), pets);
    }

    private static Path installFiles(Plugin _plugin)
    {
        NestInstaller installer = new NestInstaller(_plugin.getDataPath(), _plugin.getDataPath().resolve(LEGACY_FILE));
        installer.install().forEach(doubt -> _plugin.getLogger().log(Level.WARNING,
                "To check by hand in the files of the nests, {0}", doubt));
        return installer.folder();
    }

    /**
     * Tell if a player is in a nest, with or without a group.
     *
     * @param _player the player
     * @return whether they are in the world of the nests
     */
    public boolean isInNest(Player _player)
    {
        return m_world.is(_player.getWorld());
    }

    /**
     * Get the nest that a frame opens.
     *
     * @param _frame the frame
     * @return the identifier of the nest, or empty if the frame is an ordinary one
     */
    public Optional<String> nestOf(ItemFrame _frame)
    {
        return m_frames.nestOf(_frame);
    }

    /**
     * Start the listeners and the tasks. The waves are empty without MythicMobs, and the bonus of the chests needs PhatLoots.
     */
    public void start()
    {
        m_listeners.forEach(this::register);
        if (m_plugin.getServer().getPluginManager().isPluginEnabled(PHAT_LOOTS))
        {
            register(new ChestListener(m_expeditions, m_settings));
        }
        else
        {
            m_plugin.getLogger().warning("PhatLoots is missing, so the difficulty never changes the chests of the nests");
        }
        if (!m_plugin.getServer().getPluginManager().isPluginEnabled(MYTHIC_MOBS))
        {
            m_plugin.getLogger().warning("MythicMobs is missing, so the waves of the nests have no monster");
        }
        m_plugin.getServer().getScheduler().runTaskTimer(m_plugin, m_waves::tick, 1, 1);
        m_plugin.getServer().getScheduler().runTaskTimer(m_plugin, m_expeditions::tick, TICKS_PER_SECOND,
                TICKS_PER_SECOND);
        m_plugin.getServer().getScheduler().runTask(m_plugin, this::checkWorld);
    }

    /**
     * Bring every group back to its entrance and remove the monsters. Call it before the players are saved.
     */
    public void stop()
    {
        m_expeditions.closeAll();
        m_waves.stopAll();
    }

    /**
     * Take a player out of their group without moving them. The group goes on without them.
     *
     * @param _player the player
     * @return where the exit of the nest leads, or empty if the player has no group
     */
    public Optional<Location> leaveGroup(Player _player)
    {
        return m_expeditions.remove(_player).map(left -> m_exits.destinationOf(_player, left.nest().entrance()));
    }

    /**
     * Get the calendar, for the intendant.
     *
     * @return the menu
     */
    public CalendarMenu calendar()
    {
        return m_calendar;
    }

    /**
     * Get what tells the other modules where a player stands with each nest.
     *
     * @return the service
     */
    public NestStatuses statuses()
    {
        return m_statuses;
    }

    /**
     * Get the commands of the module.
     *
     * @return the commands, to register
     */
    public List<CommandProvider> commands()
    {
        return List.of(m_command);
    }

    /**
     * Report a missing world. Another plugin loads it, maybe after this one, so the check waits for the first tick.
     */
    private void checkWorld()
    {
        if (m_plugin.getServer().getWorld(m_settings.world()) == null)
        {
            m_plugin.getLogger().log(Level.SEVERE, "The world {0} is not loaded, so nobody can enter the nests",
                    m_settings.world());
        }
    }

    private void register(Listener _listener)
    {
        m_plugin.getServer().getPluginManager().registerEvents(_listener, m_plugin);
    }
}
