package fr.byxis.analytics;

import fr.byxis.fireland.Fireland;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;

/**
 * Buffer the analytics events in memory and save them in batches through the {@link AnalyticsRepository}.
 * Events are added from the game thread and written by {@link #flushToDB()}.
 */
public class DataCollector
{
    private static final Logger LOGGER = Logger.getLogger("Fireland");

    private final Queue<LogEntry> m_buffer = new ConcurrentLinkedQueue<>();
    private final Fireland m_fireland;
    private final AnalyticsRepository m_repository;

    /**
     * Create the collector.
     *
     * @param _fireland   the plugin, used to schedule asynchronous flushes
     * @param _repository where the buffered events are saved
     */
    public DataCollector(Fireland _fireland, AnalyticsRepository _repository)
    {
        this.m_fireland = _fireland;
        this.m_repository = _repository;
    }

    /**
     * Write every buffered entry to the database.
     * Blocking call: from the game, use {@link #flushAsync()} instead.
     * If the insert fails, the entries are put back in the buffer for the next flush.
     */
    public synchronized void flushToDB()
    {
        List<LogEntry> toSave = drainStorableEntries();
        if (toSave.isEmpty())
        {
            return;
        }

        try
        {
            m_repository.insertEntries(toSave);
            if (LOGGER.isLoggable(Level.INFO))
            {
                LOGGER.info("Flushed " + toSave.size() + " analytics entries to the database.");
            }
        }
        catch (SQLException e)
        {
            m_buffer.addAll(toSave);
            if (LOGGER.isLoggable(Level.SEVERE))
            {
                LOGGER.log(Level.SEVERE, "Could not flush analytics data, " + toSave.size() + " entries kept for the next flush", e);
            }
        }
    }

    private List<LogEntry> drainStorableEntries()
    {
        List<LogEntry> entries = new ArrayList<>();
        for (LogEntry entry = m_buffer.poll(); entry != null; entry = m_buffer.poll())
        {
            if (entry.isStorable())
            {
                entries.add(entry);
            }
        }
        return entries;
    }

    /**
     * Run {@link #flushToDB()} on an asynchronous task.
     */
    public void flushAsync()
    {
        Bukkit.getScheduler().runTaskAsynchronously(m_fireland, this::flushToDB);
    }

    /**
     * Add an event to the buffer. It is stored at the next flush.
     *
     * @param _entry the event to store
     */
    public void logEvent(LogEntry _entry)
    {
        m_buffer.add(_entry);
    }

    /**
     * Get the number of events waiting for the next flush.
     *
     * @return the buffer size
     */
    public int getBufferSize()
    {
        return m_buffer.size();
    }
}
