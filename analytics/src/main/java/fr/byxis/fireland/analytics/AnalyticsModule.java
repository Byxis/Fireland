package fr.byxis.fireland.analytics;

import fr.byxis.fireland.analytics.command.CommandSupport;
import fr.byxis.fireland.analytics.command.FactCommands;
import fr.byxis.fireland.analytics.command.HeatmapCommands;
import fr.byxis.fireland.analytics.command.MapArguments;
import fr.byxis.fireland.analytics.command.MapCommands;
import fr.byxis.fireland.analytics.command.StatsCommand;
import fr.byxis.fireland.analytics.fact.FactRecorder;
import fr.byxis.fireland.analytics.fact.FactRepository;
import fr.byxis.fireland.analytics.fact.FactRetention;
import fr.byxis.fireland.analytics.fact.FactTotals;
import fr.byxis.fireland.analytics.fact.FactType;
import fr.byxis.fireland.analytics.fact.ItemNames;
import fr.byxis.fireland.analytics.fact.PlayerFactType;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.analytics.listener.CombatListener;
import fr.byxis.fireland.analytics.listener.ConsumptionListener;
import fr.byxis.fireland.analytics.listener.CreatureListener;
import fr.byxis.fireland.analytics.listener.DeathListener;
import fr.byxis.fireland.analytics.listener.LootListener;
import fr.byxis.fireland.analytics.listener.Samplers;
import fr.byxis.fireland.analytics.listener.SessionListener;
import fr.byxis.fireland.analytics.map.MapArea;
import fr.byxis.fireland.analytics.map.MapImages;
import fr.byxis.fireland.analytics.map.MapScanner;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.RepositoryException;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.Server;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;

/**
 * The statistics of the server. This is the only class that the plugin has to know: it creates the others.
 */
public class AnalyticsModule
{
    private static final int MAXIMUM_WAITING_FACTS = 50_000;
    private static final int DELETED_AT_ONCE = 1000;
    private static final long TICKS_PER_MINUTE = 20L * 60;
    private static final long WRITE_TICKS = 5 * TICKS_PER_MINUTE;
    private static final long DAY_TICKS = 24 * 60 * TICKS_PER_MINUTE;
    private static final String MYTHICMOBS = "MythicMobs";
    private static final String PHATLOOTS = "PhatLoots";
    private static final String WEAPONMECHANICS = "WeaponMechanics";
    private static final String MAP_SETTINGS = "analytics.map";

    private final Plugin m_plugin;
    private final Messages m_messages;
    private final Logger m_logger;
    private final Clock m_clock = Clock.systemUTC();
    private final FactRepository m_repository;
    private final FactRecorder m_recorder;
    private final PlayerFacts m_facts;
    private final FactTotals m_totals;
    private final ItemNames m_items;
    private final Samplers m_samplers;
    private final SessionListener m_sessions;

    /**
     * Create the module.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _database the database, with the tables of {@link AnalyticsSchema}
     * @param _messages the texts
     * @param _identify  gives the identifier of an item of the catalog, or empty for any other item
     */
    public AnalyticsModule(Plugin _plugin, Database _database, Messages _messages,
                           Function<ItemStack, Optional<String>> _identify)
    {
        this.m_plugin = _plugin;
        this.m_messages = _messages;
        this.m_logger = _plugin.getLogger();
        this.m_repository = new FactRepository(_database);
        this.m_recorder = new FactRecorder(m_repository::insertAll, MAXIMUM_WAITING_FACTS, m_logger);
        this.m_facts = new PlayerFacts(m_recorder, m_clock, _plugin.getPluginMeta().getVersion());
        this.m_totals = new FactTotals(m_facts);
        this.m_items = new ItemNames(_identify);
        this.m_samplers = new Samplers(m_facts, () -> _plugin.getServer().getTPS()[0]);
        this.m_sessions = new SessionListener(m_facts, m_clock);
    }

    /**
     * Get what the other modules use to record their own facts.
     *
     * @return the entry point
     */
    public PlayerFacts facts()
    {
        return m_facts;
    }

    /**
     * Start to record. The loots are recorded only if PhatLoots is there, the creatures only if MythicMobs is, and the
     * hits only if WeaponMechanics is.
     */
    public void start()
    {
        PluginManager plugins = m_plugin.getServer().getPluginManager();
        plugins.registerEvents(new DeathListener(m_facts, m_items), m_plugin);
        plugins.registerEvents(new ConsumptionListener(m_facts, m_items), m_plugin);
        plugins.registerEvents(m_sessions, m_plugin);
        if (plugins.isPluginEnabled(PHATLOOTS))
        {
            plugins.registerEvents(new LootListener(m_facts, m_items), m_plugin);
        }
        else
        {
            m_logger.warning("PhatLoots is missing, so the loots are not recorded");
        }
        if (plugins.isPluginEnabled(MYTHICMOBS))
        {
            plugins.registerEvents(new CreatureListener(m_totals), m_plugin);
        }
        else
        {
            m_logger.warning("MythicMobs is missing, so the kills of creatures are not recorded");
        }
        if (plugins.isPluginEnabled(WEAPONMECHANICS))
        {
            plugins.registerEvents(new CombatListener(m_totals, m_items), m_plugin);
        }
        else
        {
            m_logger.warning("WeaponMechanics is missing, so the hits are not recorded");
        }

        BukkitScheduler scheduler = m_plugin.getServer().getScheduler();
        Server server = m_plugin.getServer();
        scheduler.runTaskTimer(m_plugin, m_totals::record, WRITE_TICKS, WRITE_TICKS);
        scheduler.runTaskTimer(m_plugin, () -> m_samplers.recordPresence(server.getOnlinePlayers()),
                TICKS_PER_MINUTE, TICKS_PER_MINUTE);
        scheduler.runTaskTimer(m_plugin, () -> m_samplers.recordServer(server.getOnlinePlayers(),
                server.getWorlds().getFirst().getSpawnLocation()), WRITE_TICKS, WRITE_TICKS);
        scheduler.runTaskTimerAsynchronously(m_plugin, m_recorder::flush, WRITE_TICKS, WRITE_TICKS);
        scheduler.runTaskTimerAsynchronously(m_plugin, this::deleteExpiredFacts, TICKS_PER_MINUTE, DAY_TICKS);
    }

    /**
     * End the sessions of the connected players and write the waiting facts. Call it before the database closes.
     */
    public void stop()
    {
        m_totals.record();
        m_plugin.getServer().getOnlinePlayers().forEach(m_sessions::record);
        if (!m_recorder.flush())
        {
            m_logger.log(Level.SEVERE, "{0} facts are lost", m_recorder.pending());
        }
    }

    /**
     * Create the /stats command.
     *
     * @param _otherTypes the types recorded by the other modules, to rank them too
     * @return the command, to register
     */
    public CommandProvider command(FactType... _otherTypes)
    {
        BukkitScheduler scheduler = m_plugin.getServer().getScheduler();
        List<String> types = Stream.<FactType[]>of(PlayerFactType.values(), _otherTypes).flatMap(Stream::of).map(FactType::name)
                .toList();
        CommandSupport support = new CommandSupport(m_messages,
                task -> scheduler.runTaskAsynchronously(m_plugin, task),
                task -> scheduler.runTask(m_plugin, task), m_logger, types);
        MapImages images = new MapImages(m_plugin.getDataPath());
        MapArguments arguments = new MapArguments(support, this::readMapSettings);
        return new StatsCommand(
                new FactCommands(support, m_recorder, m_repository, m_clock),
                new MapCommands(support, arguments, new MapScanner(m_plugin, images), images),
                new HeatmapCommands(support, arguments, m_repository, images, m_clock));
    }

    private MapArea readMapSettings()
    {
        ConfigurationSection settings = m_plugin.getConfig().getConfigurationSection(MAP_SETTINGS);
        if (settings == null)
        {
            throw new IllegalArgumentException("it does not exist");
        }
        return MapArea.from(settings);
    }

    private void deleteExpiredFacts()
    {
        try
        {
            int deleted = new FactRetention(m_repository, m_clock, DELETED_AT_ONCE).deleteExpired();
            m_logger.log(Level.INFO, "Deleted {0} facts older than two years", deleted);
        }
        catch (RepositoryException e)
        {
            m_logger.log(Level.WARNING, "Could not delete the old facts, the next try is tomorrow", e);
        }
    }
}
