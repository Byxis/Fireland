package fr.byxis.fireland.analytics.fact;

import fr.byxis.fireland.core.persistence.RepositoryException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Keep the new facts in memory, then write them together. Every method can be called from any thread.
 *
 * <p>Facts that could not be written stay in memory for the next time. Above a limit the oldest ones are dropped, so a
 * database that is down for hours never fills the memory of the server.</p>
 */
public class FactRecorder
{
    private final Consumer<List<Fact>> m_writer;
    private final int m_limit;
    private final Logger m_logger;
    private final Object m_writeLock = new Object();
    private final Deque<Fact> m_waiting = new ArrayDeque<>();
    private int m_dropped;

    /**
     * Create the recorder.
     *
     * @param _writer writes facts in the database, all of them or none
     * @param _limit  how many facts can wait
     * @param _logger the logger that reports the lost facts
     */
    public FactRecorder(Consumer<List<Fact>> _writer, int _limit, Logger _logger)
    {
        this.m_writer = _writer;
        this.m_limit = _limit;
        this.m_logger = _logger;
    }

    /**
     * Keep a fact until the next write.
     *
     * @param _fact the fact
     */
    public void record(Fact _fact)
    {
        synchronized (m_waiting)
        {
            m_waiting.addLast(_fact);
            dropAboveLimit();
        }
    }

    /**
     * Count the facts that are not written yet.
     *
     * @return how many facts wait in memory
     */
    public int pending()
    {
        synchronized (m_waiting)
        {
            return m_waiting.size();
        }
    }

    /**
     * Write the waiting facts. This blocks until the database answers, and waits for a write that already started.
     *
     * @return false if the facts could not be written, in which case they are kept and the reason is logged
     */
    public boolean flush()
    {
        synchronized (m_writeLock)
        {
            List<Fact> facts = takeAll();
            if (facts.isEmpty())
            {
                return true;
            }
            try
            {
                m_writer.accept(facts);
                return true;
            }
            catch (RepositoryException e)
            {
                putBack(facts);
                m_logger.log(Level.WARNING, "Could not write " + facts.size() + " facts, they are kept for the next time", e);
                return false;
            }
        }
    }

    private List<Fact> takeAll()
    {
        synchronized (m_waiting)
        {
            if (m_dropped > 0)
            {
                m_logger.log(Level.WARNING, m_dropped + " facts were lost, because too many were waiting for the database");
                m_dropped = 0;
            }
            List<Fact> facts = new ArrayList<>(m_waiting);
            m_waiting.clear();
            return facts;
        }
    }

    private void putBack(List<Fact> _facts)
    {
        synchronized (m_waiting)
        {
            _facts.reversed().forEach(m_waiting::addFirst);
            dropAboveLimit();
        }
    }

    private void dropAboveLimit()
    {
        while (m_waiting.size() > m_limit)
        {
            m_waiting.removeFirst();
            m_dropped++;
        }
    }
}
