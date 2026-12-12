package fr.byxis.analytics.events;

import com.codisimus.plugins.phatloots.events.PlayerLootEvent;
import fr.byxis.analytics.DataCollector;
import fr.byxis.analytics.LogEntry;
import fr.byxis.analytics.LogType;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Record every PhatLoots chest opening. Needs the PhatLoots plugin.
 */
public class ChestOpeningEvent implements Listener
{
    private static final Logger LOGGER = Logger.getLogger("Fireland");

    private final DataCollector m_dataCollector;

    /**
     * Create the listener.
     *
     * @param _dataCollector where the events are recorded
     */
    public ChestOpeningEvent(DataCollector _dataCollector)
    {
        m_dataCollector = _dataCollector;
    }

    /**
     * Record the opening at the looter's location, and warn about loot tables the analytics do not know.
     *
     * @param _event the PhatLoots loot event
     */
    @EventHandler
    public void onPhatLoot(PlayerLootEvent _event)
    {
        String lootName = _event.getPhatLoot().getName();
        LogType type = LogType.fromPhatLootName(lootName);
        m_dataCollector.logEvent(LogEntry.forPlayer(_event.getLooter(), type));

        if (type == LogType.UNKNOWN_LOOT && LOGGER.isLoggable(Level.WARNING))
        {
            LOGGER.warning("Unknown loot chest opened: " + lootName);
        }
    }
}
