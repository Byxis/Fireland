package fr.byxis.fireland.core.session;

import java.time.InstantSource;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Every kind of player data, one store for each. A module adds its repository when the plugin starts.
 */
public class Sessions implements AutoCloseable
{
    private static final int CLOSE_LIMIT_SECONDS = 30;

    private final Logger m_logger;
    private final ExecutorService m_saver = Executors.newSingleThreadExecutor(
            task -> new Thread(task, "fireland-sessions"));
    private final List<SessionStore<?>> m_stores = new CopyOnWriteArrayList<>();
    private final List<SavedWithWorld> m_others = new CopyOnWriteArrayList<>();

    /**
     * Create the sessions, without any store.
     *
     * @param _logger the logger that reports a failed save
     */
    public Sessions(Logger _logger)
    {
        this.m_logger = _logger;
    }

    /**
     * Add a kind of player data. Call it before the first player joins.
     *
     * @param _repository the stored data
     * @param <T>         the data of one player, which must be immutable
     * @return the store that gives the data of the connected players
     */
    public <T> SessionStore<T> add(PlayerDataRepository<T> _repository)
    {
        SessionStore<T> store = new SessionStore<>(_repository, m_saver, InstantSource.system(), m_logger);
        m_stores.add(store);
        return store;
    }

    /**
     * Add data that is not loaded for each player, but that must be saved at the same moment. Its owner saves it alone when
     * the server stops.
     *
     * @param _data the data
     */
    public void add(SavedWithWorld _data)
    {
        m_others.add(_data);
    }

    /**
     * Save everything that changed, as it is now. The work is done off the main thread.
     */
    public void saveAll()
    {
        m_stores.forEach(SessionStore::saveAll);
        m_others.forEach(SavedWithWorld::saveAll);
    }

    /**
     * Save every player and wait for the end. Call it when the server stops, before the database closes.
     */
    @Override
    public void close()
    {
        m_stores.forEach(SessionStore::saveAll);
        m_saver.shutdown();
        try
        {
            if (!m_saver.awaitTermination(CLOSE_LIMIT_SECONDS, TimeUnit.SECONDS))
            {
                m_logger.severe("The players took too long to save");
            }
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
        }
        long unsaved = m_stores.stream().mapToLong(SessionStore::countUnsaved).sum();
        if (unsaved > 0)
        {
            m_logger.log(Level.SEVERE, "{0} player sessions could not be saved", unsaved);
        }
    }

    void load(UUID _uuid)
    {
        m_stores.forEach(store -> store.load(_uuid));
    }

    boolean join(UUID _uuid)
    {
        boolean isComplete = true;
        for (SessionStore<?> store : m_stores)
        {
            isComplete &= store.join(_uuid);
        }
        return isComplete;
    }

    void leave(UUID _uuid)
    {
        m_stores.forEach(store -> store.leave(_uuid));
        m_others.forEach(data -> data.save(_uuid));
    }
}
