package fr.byxis.fireland.faction;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The players who are no longer in a faction. Only the ones that wait for something stay in memory: a player to tell, or the
 * next save.
 */
class Departures
{
    private final Map<Key, Departure> m_unread = new ConcurrentHashMap<>();
    private final Map<Key, Departure> m_unsaved = new ConcurrentHashMap<>();

    /**
     * Add what the database holds.
     *
     * @param _unread the departures that the players do not know yet
     */
    void load(List<Departure> _unread)
    {
        _unread.forEach(departure -> m_unread.put(Key.of(departure), departure));
    }

    /**
     * Remember a departure until it is saved, and until its player is told.
     *
     * @param _departure the departure
     */
    void add(Departure _departure)
    {
        m_unsaved.put(Key.of(_departure), _departure);
        if (_departure.isUnread())
        {
            m_unread.put(Key.of(_departure), _departure);
        }
        else
        {
            m_unread.remove(Key.of(_departure));
        }
    }

    /**
     * Get what a player still has to be told, only once.
     *
     * @param _player the player
     * @return the departures
     */
    List<Departure> takeUnread(UUID _player)
    {
        List<Departure> unread = m_unread.values().stream().filter(departure -> departure.player().equals(_player))
                .toList();
        unread.forEach(departure -> add(departure.asRead()));
        return unread;
    }

    /**
     * Get what is not saved yet.
     *
     * @return the departures
     */
    Collection<Departure> unsaved()
    {
        return List.copyOf(m_unsaved.values());
    }

    /**
     * Forget what was just saved, except what changed since.
     *
     * @param _saved the departures
     */
    void markSaved(Collection<Departure> _saved)
    {
        _saved.forEach(departure -> m_unsaved.remove(Key.of(departure), departure));
    }

    private record Key(UUID player, int faction)
    {
        private static Key of(Departure _departure)
        {
            return new Key(_departure.player(), _departure.faction());
        }
    }
}
