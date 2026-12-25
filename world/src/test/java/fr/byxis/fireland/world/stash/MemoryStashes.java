package fr.byxis.fireland.world.stash;

import fr.byxis.fireland.common.task.Background;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.logging.Logger;

/**
 * The stored stashes of a test, in memory. This class contains no test.
 */
final class MemoryStashes extends StashRepository
{
    static final Duration OLD_AGE = Duration.ofDays(3);

    private Instant m_now = Instant.parse("2026-12-24T18:00:00Z");
    private Map<StashPlace, Instant> m_stored = Map.of();
    private int m_writes;
    private boolean m_isBroken;

    MemoryStashes()
    {
        super(null);
    }

    Stashes open()
    {
        Stashes stashes = new Stashes(this, new Background(Runnable::run, Runnable::run, silentLogger()), OLD_AGE, () -> m_now);
        stashes.load();
        return stashes;
    }

    private static Logger silentLogger()
    {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        return logger;
    }

    void pass(Duration _time)
    {
        m_now = m_now.plus(_time);
    }

    void setBroken(boolean _isBroken)
    {
        this.m_isBroken = _isBroken;
    }

    int writes()
    {
        return m_writes;
    }

    @Override
    public Map<StashPlace, Instant> findAll()
    {
        return m_stored;
    }

    @Override
    public void replaceAll(Map<StashPlace, Instant> _stashes)
    {
        if (m_isBroken)
        {
            throw new IllegalStateException("The database is down");
        }
        m_stored = _stashes;
        m_writes++;
    }
}
