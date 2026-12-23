package fr.byxis.fireland.core.session;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * One kind of data for the players who are connected. It is loaded before a player enters and saved after they leave.
 * In between, everything is read from memory. {@link Sessions} creates the stores.
 *
 * @param <T> the data of one player, which must be immutable
 */
public class SessionStore<T>
{
    private static final Duration LOGIN_LIMIT = Duration.ofMinutes(10);

    private final PlayerDataRepository<T> m_repository;
    private final Executor m_saver;
    private final InstantSource m_clock;
    private final Logger m_logger;
    private final Map<UUID, Session<T>> m_sessions = new ConcurrentHashMap<>();

    /**
     * Create an empty store.
     *
     * @param _repository the stored data
     * @param _saver      what runs the saves, one at a time, so an old save never replaces a newer one
     * @param _clock      the current time
     * @param _logger     the logger that reports a failed save
     */
    SessionStore(PlayerDataRepository<T> _repository, Executor _saver, InstantSource _clock, Logger _logger)
    {
        this.m_repository = _repository;
        this.m_saver = _saver;
        this.m_clock = _clock;
        this.m_logger = _logger;
    }

    /**
     * Get the data of a connected player.
     *
     * @param _uuid the player
     * @return the data, or empty if the player is not connected
     */
    public Optional<T> find(UUID _uuid)
    {
        return Optional.ofNullable(m_sessions.get(_uuid)).map(Session::data);
    }

    /**
     * Get the players whose data is loaded.
     *
     * @return a copy of their identifiers
     */
    public Set<UUID> players()
    {
        return Set.copyOf(m_sessions.keySet());
    }

    /**
     * Change the data of a connected player. The change is saved later.
     *
     * @param _uuid   the player
     * @param _change gives the new data from the current one, without any other effect
     * @return the new data
     * @throws IllegalStateException if the player is not connected
     */
    public T update(UUID _uuid, UnaryOperator<T> _change)
    {
        Session<T> session = m_sessions.computeIfPresent(_uuid,
                (uuid, current) -> current.withData(_change.apply(current.data())));
        if (session == null)
        {
            throw new IllegalStateException("No session for the player " + _uuid);
        }
        return session.data();
    }

    /**
     * Change the data of a connected player and save only this change now. Everything else still waits for the common
     * save, so a crash never separates it from the inventory. Use it only after a payment in tokens, which is never lost.
     * The database is written off the main thread.
     *
     * @param _uuid   the player
     * @param _change gives the new data from any older one, without any other effect
     * @return the new data
     * @throws IllegalStateException if the player is not connected
     */
    public T updateNow(UUID _uuid, UnaryOperator<T> _change)
    {
        T data = update(_uuid, _change);
        m_saver.execute(() -> save(_uuid, _change));
        return data;
    }

    /**
     * Prepare the data of a player who is connecting. This may read the database, so call it off the main thread.
     * Data that is still in memory is kept, because it is newer than the database.
     *
     * @param _uuid the player
     */
    void load(UUID _uuid)
    {
        Instant now = m_clock.instant();
        if (m_sessions.computeIfPresent(_uuid, (uuid, session) -> session.expect(now)) == null)
        {
            Session<T> loaded = Session.loaded(m_repository.load(_uuid), now);
            m_sessions.merge(_uuid, loaded, (session, ignored) -> session.expect(now));
        }
    }

    /**
     * Mark a player as connected.
     *
     * @param _uuid the player
     * @return false if the data of the player was not loaded
     */
    boolean join(UUID _uuid)
    {
        return m_sessions.computeIfPresent(_uuid, (uuid, session) -> session.connect()) != null;
    }

    /**
     * Save the data of a player who left, then forget it. The session stays if the player is already coming back.
     *
     * @param _uuid the player
     */
    void leave(UUID _uuid)
    {
        Session<T> session = m_sessions.computeIfPresent(_uuid, (uuid, current) -> current.disconnect());
        if (session != null)
        {
            m_saver.execute(() -> save(_uuid, saved -> session.data()));
        }
    }

    /**
     * Save every session that changed, as it is now, and forget the players who never finished their connection.
     */
    void saveAll()
    {
        Map<UUID, Session<T>> sessions = Map.copyOf(m_sessions);
        m_saver.execute(() -> sessions.forEach((uuid, session) -> save(uuid, saved -> session.data())));
    }

    /**
     * Tell how many players have changes that are not in the database.
     *
     * @return the number of sessions to save
     */
    long countUnsaved()
    {
        return m_sessions.values().stream().filter(Session::isChanged).count();
    }

    private void save(UUID _uuid, UnaryOperator<T> _change)
    {
        Session<T> session = m_sessions.get(_uuid);
        if (session == null)
        {
            return;
        }
        try
        {
            T data = _change.apply(session.saved());
            if (!data.equals(session.saved()))
            {
                m_repository.save(_uuid, data);
            }
            Instant oldestLogin = m_clock.instant().minus(LOGIN_LIMIT);
            m_sessions.computeIfPresent(_uuid, (uuid, current) ->
            {
                Session<T> saved = current.withSaved(data);
                return saved.isOver(oldestLogin) ? null : saved;
            });
        }
        catch (RuntimeException e)
        {
            m_logger.log(Level.SEVERE, "Could not save the player " + _uuid + ", the next save will try again", e);
        }
    }
}
