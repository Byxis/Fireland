package fr.byxis.analytics;

import fr.byxis.analytics.events.ChestOpeningEvent;
import fr.byxis.analytics.events.DataSaveEvent;
import fr.byxis.analytics.events.PlayerDeath;
import fr.byxis.analytics.tool.AsyncMapScanner;
import fr.byxis.analytics.tool.HeatMapRenderer;
import fr.byxis.fireland.Fireland;

public class AnalyticsManager
{
    private final Fireland m_main;
    private final DataCollector m_dataCollector;
    private final AsyncMapScanner m_mapScanner;
    private final HeatMapRenderer m_heatMapRenderer;

    public AnalyticsManager(Fireland _main)
    {
        this.m_main = _main;
        this.m_dataCollector = new DataCollector(_main, _main.getDatabaseManager());
        this.m_mapScanner = new AsyncMapScanner(_main);
        this.m_heatMapRenderer = new HeatMapRenderer();
    }

    public void registerEvents()
    {
        m_main.getServer().getPluginManager().registerEvents(new PlayerDeath(m_dataCollector), m_main);
        m_main.getServer().getPluginManager().registerEvents(new DataSaveEvent(m_dataCollector), m_main);

        // PhatLoots est optionnel : sans lui, on ne suit pas les ouvertures de coffres
        if (m_main.getServer().getPluginManager().isPluginEnabled("PhatLoots"))
        {
            m_main.getServer().getPluginManager().registerEvents(new ChestOpeningEvent(m_dataCollector), m_main);
        }
        else
        {
            m_main.getLogger().warning("PhatLoots not found, chest openings will not be tracked by the analytics.");
        }
    }

    /**
     * Save what is still in the buffer. Called from onDisable, so it runs on the main thread.
     */
    public void close()
    {
        m_dataCollector.flushToDB();
    }

    public DataCollector getDataCollector()
    {
        return m_dataCollector;
    }

    public AsyncMapScanner getMapScanner()
    {
        return m_mapScanner;
    }

    public HeatMapRenderer getHeatMapRenderer()
    {
        return m_heatMapRenderer;
    }
}
