package fr.byxis.fireland.faction.bunker;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;

/**
 * The blocks of the bunkers. A bunker is checked at the first visit after each start of the server, so its blocks always
 * match its level. Call it on the main thread.
 */
public class BunkerSites
{
    private final BunkerBuilder m_builder;
    private final Map<Integer, Location> m_entrances = new HashMap<>();
    private final Set<Integer> m_closed = new HashSet<>();
    private final Map<Integer, Map<UUID, Runnable>> m_waiting = new HashMap<>();

    /**
     * Create the sites.
     *
     * @param _builder places the blocks
     */
    public BunkerSites(BunkerBuilder _builder)
    {
        this.m_builder = _builder;
    }

    /**
     * Get where the players arrive.
     *
     * @param _bunker the bunker
     * @return the entrance, or empty if the bunker must be built first
     */
    Optional<Location> entranceOf(Bunker _bunker)
    {
        return Optional.ofNullable(m_entrances.get(_bunker.faction())).map(Location::clone);
    }

    /**
     * Build a bunker. Nobody can enter before the end. Nothing happens at the end if the bunker was erased meanwhile.
     *
     * @param _bunker the bunker
     */
    void build(Bunker _bunker)
    {
        close(_bunker.faction());
        m_entrances.remove(_bunker.faction());
        m_builder.build(_bunker, entrance ->
        {
            if (isClosed(_bunker.faction()))
            {
                entrance.ifPresent(location -> m_entrances.put(_bunker.faction(), location));
                reopen(_bunker.faction());
            }
        });
    }

    /**
     * Do something for a player when a closed bunker is open again, even if it could not be built. A player waits only once
     * for each bunker.
     *
     * @param _faction the number of the faction
     * @param _player  the player
     * @param _action  what to do
     */
    void whenOpen(int _faction, UUID _player, Runnable _action)
    {
        m_waiting.computeIfAbsent(_faction, faction -> new LinkedHashMap<>()).put(_player, _action);
    }

    /**
     * Empty the place of a bunker that does not exist any more.
     *
     * @param _bunker the bunker
     */
    void erase(Bunker _bunker)
    {
        m_entrances.remove(_bunker.faction());
        m_closed.remove(_bunker.faction());
        m_waiting.remove(_bunker.faction());
        m_builder.erase(_bunker);
    }

    /**
     * Tell whether a look exists for a level.
     *
     * @param _skin  the look
     * @param _level the level of the bunker
     * @return true if it can be built
     */
    public boolean has(String _skin, int _level)
    {
        return m_builder.has(_skin, _level);
    }

    /**
     * Refuse the visits and the other works of a bunker until {@link #reopen(int)}.
     *
     * @param _faction the number of the faction
     */
    void close(int _faction)
    {
        m_closed.add(_faction);
    }

    /**
     * Accept the visits again, starting with the players who wait.
     *
     * @param _faction the number of the faction
     */
    void reopen(int _faction)
    {
        m_closed.remove(_faction);
        Optional.ofNullable(m_waiting.remove(_faction)).ifPresent(waiting -> waiting.values().forEach(Runnable::run));
    }

    /**
     * Tell whether a bunker is being changed.
     *
     * @param _faction the number of the faction
     * @return true if nobody can enter
     */
    boolean isClosed(int _faction)
    {
        return m_closed.contains(_faction);
    }
}
