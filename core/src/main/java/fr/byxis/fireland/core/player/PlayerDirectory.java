package fr.byxis.fireland.core.player;

import java.time.InstantSource;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Find a player by name or by identifier, connected or not, without asking Mojang.
 * The players stay in memory, so a search never waits for the database.
 */
public class PlayerDirectory
{
    private final PlayerRepository m_repository;
    private final InstantSource m_clock;
    private final Map<UUID, KnownPlayer> m_byUuid = new ConcurrentHashMap<>();
    private final Map<String, KnownPlayer> m_byName = new ConcurrentHashMap<>();

    /**
     * Create the directory and load every known player.
     *
     * @param _repository the stored players
     */
    public PlayerDirectory(PlayerRepository _repository)
    {
        this(_repository, InstantSource.system());
    }

    /**
     * Create the directory with another clock.
     *
     * @param _repository the stored players
     * @param _clock      the current time
     */
    PlayerDirectory(PlayerRepository _repository, InstantSource _clock)
    {
        this.m_repository = _repository;
        this.m_clock = _clock;
        _repository.findAll().forEach(this::remember);
    }

    /**
     * Store a player who joins, with the current name. This writes to the database, so call it off the main thread.
     *
     * @param _uuid the identifier of the player
     * @param _name the name of the player
     */
    public void register(UUID _uuid, String _name)
    {
        KnownPlayer player = new KnownPlayer(_uuid, _name);
        if (!player.equals(m_byUuid.get(_uuid)) || !player.equals(m_byName.get(toKey(_name))))
        {
            m_repository.save(player, m_clock.instant());
        }
        remember(player);
    }

    private synchronized void remember(KnownPlayer _player)
    {
        KnownPlayer previous = m_byUuid.put(_player.uuid(), _player);
        if (previous != null)
        {
            m_byName.remove(toKey(previous.name()), previous);
        }
        m_byName.put(toKey(_player.name()), _player);
    }

    /**
     * Find a player by name. If a name changed hands, this gives the last player seen with it.
     *
     * @param _name the name, in upper or lower case
     * @return the player, or empty if nobody with this name ever joined
     */
    public Optional<KnownPlayer> findByName(String _name)
    {
        return Optional.ofNullable(m_byName.get(toKey(_name)));
    }

    /**
     * Find a player by identifier.
     *
     * @param _uuid the identifier
     * @return the player, or empty if this player never joined
     */
    public Optional<KnownPlayer> find(UUID _uuid)
    {
        return Optional.ofNullable(m_byUuid.get(_uuid));
    }

    /**
     * Get every known player.
     *
     * @return a copy of the list, in no particular order
     */
    public Collection<KnownPlayer> all()
    {
        return List.copyOf(m_byUuid.values());
    }

    private static String toKey(String _name)
    {
        return _name.toLowerCase(Locale.ROOT);
    }
}
