package fr.byxis.analytics.events;

import fr.byxis.analytics.DataCollector;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldSaveEvent;

/**
 * Flush the analytics buffer every time the main world is saved.
 */
public class DataSaveEvent implements Listener
{
    private final DataCollector m_collector;

    /**
     * Create the listener.
     *
     * @param _collector the collector to flush
     */
    public DataSaveEvent(DataCollector _collector)
    {
        this.m_collector = _collector;
    }

    /**
     * Start an asynchronous flush when the world named "world" is saved.
     *
     * @param _event the world save event
     */
    @EventHandler
    public void onWorldSaveEvent(WorldSaveEvent _event)
    {
        if ("world".equalsIgnoreCase(_event.getWorld().getName()))
        {
            m_collector.flushAsync();
        }
    }
}
