package fr.byxis.analytics;

import fr.byxis.analytics.events.ChestOpeningEvent;
import fr.byxis.analytics.events.DataSaveEvent;
import fr.byxis.analytics.events.PlayerDeath;
import fr.byxis.analytics.tool.AsyncMapScanner;
import fr.byxis.analytics.tool.HeatMapRenderer;
import fr.byxis.fireland.Fireland;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.plugin.PluginManager;

/**
 * Entry point of the analytics: owns the collector, the map scanner and the heatmap renderer,
 * and registers the listeners that record the events.
 */
public class AnalyticsManager
{
    private static final Logger LOGGER = Logger.getLogger("Fireland");

    private final Fireland m_main;
    private final AnalyticsRepository m_repository;
    private final DataCollector m_dataCollector;
    private final AsyncMapScanner m_mapScanner;
    private final HeatMapRenderer m_heatMapRenderer;

    /**
     * Create the analytics components. The analytics_logs table is created and migrated here if needed.
     *
     * @param _main the plugin
     */
    public AnalyticsManager(Fireland _main)
    {
        this.m_main = _main;
        this.m_repository = new AnalyticsRepository(_main.getDatabaseManager().getFirelandConnection());
        this.m_repository.initTable();
        this.m_dataCollector = new DataCollector(_main, m_repository);
        this.m_mapScanner = new AsyncMapScanner(_main);
        this.m_heatMapRenderer = new HeatMapRenderer();
    }

    /**
     * Register the analytics listeners.
     * Chest openings are tracked only when the optional PhatLoots plugin is enabled.
     */
    public void registerEvents()
    {
        PluginManager pluginManager = Bukkit.getPluginManager();
        pluginManager.registerEvents(new PlayerDeath(m_dataCollector), m_main);
        pluginManager.registerEvents(new DataSaveEvent(m_dataCollector), m_main);

        if (pluginManager.isPluginEnabled("PhatLoots"))
        {
            pluginManager.registerEvents(new ChestOpeningEvent(m_dataCollector), m_main);
        }
        else
        {
            LOGGER.warning("PhatLoots not found, chest openings will not be tracked by the analytics.");
        }
    }

    /**
     * Save what is still in the buffer. Called from onDisable, so it runs on the main thread.
     */
    public void close()
    {
        m_dataCollector.flushToDB();
    }

    /**
     * Get the repository that reads and writes the stored events.
     *
     * @return the analytics repository
     */
    public AnalyticsRepository getRepository()
    {
        return m_repository;
    }

    /**
     * Get the collector that buffers and stores the events.
     *
     * @return the data collector
     */
    public DataCollector getDataCollector()
    {
        return m_dataCollector;
    }

    /**
     * Get the scanner that renders the world into a map image.
     *
     * @return the map scanner
     */
    public AsyncMapScanner getMapScanner()
    {
        return m_mapScanner;
    }

    /**
     * Get the renderer that draws the events over a map image.
     *
     * @return the heatmap renderer
     */
    public HeatMapRenderer getHeatMapRenderer()
    {
        return m_heatMapRenderer;
    }
}
