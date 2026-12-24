package fr.byxis.fireland.faction;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The players who are no longer in a faction, each with their last departure from it.
 */
class Departures
{
    private final Map<Key, Departure> m_all = new ConcurrentHashMap<>();
    private final Map<Key, Departure> m_unsaved = new ConcurrentHashMap<>();

    /**
     * Add what the database holds.
     *
     * @param _departures the departures
     */
    void load(List<Departure> _departures)
    {
        _departures.forEach(departure -> m_all.put(Key.of(departure), departure));
    }

    /**
     * Remember a departure.
     *
     * @param _departure the departure
     */
    void add(Departure _departure)
    {
        m_unsaved.put(Key.of(_departure), _departure);
        m_all.put(Key.of(_departure), _departure);
    }

    /**
     * Get what a player still has to be told, only once.
     *
     * @param _player the player
     * @return the departures
     */
    List<Departure> takeUnread(UUID _player)
    {
        List<Departure> unread = m_all.values().stream()
                .filter(departure -> departure.isUnread() && departure.player().equals(_player)).toList();
        unread.forEach(departure -> add(departure.asRead()));
        return unread;
    }

    /**
     * Get the recent departures of a player.
     *
     * @param _player the player
     * @param _date   when a departure starts to be recent
     * @return the departures after this date
     */
    List<Departure> of(UUID _player, Instant _date)
    {
        return m_all.values().stream()
                .filter(departure -> departure.player().equals(_player) && departure.date().isAfter(_date)).toList();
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
