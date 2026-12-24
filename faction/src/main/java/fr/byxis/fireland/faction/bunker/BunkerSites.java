package fr.byxis.fireland.faction.bunker;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Location;

/**
 * The blocks of the bunkers. A bunker is built again at the first visit after each start of the server, so its blocks always
 * match its level. Call it on the main thread.
 */
public class BunkerSites
{
    private final BunkerBuilder m_builder;
    private final Map<Integer, Location> m_entrances = new HashMap<>();
    private final Set<Integer> m_closed = new HashSet<>();
    private final Set<Integer> m_prepared = new HashSet<>();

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
     * Get where the players arrive, and build the bunker if nobody visited it since the start.
     *
     * @param _bunker the bunker
     * @return the entrance, or empty if the bunker cannot be built
     */
    Optional<Location> entranceOf(Bunker _bunker)
    {
        Location known = m_entrances.get(_bunker.faction());
        return known == null ? rebuild(_bunker) : Optional.of(known.clone());
    }

    /**
     * Build a bunker again.
     *
     * @param _bunker the bunker
     * @return the entrance, or empty if the bunker cannot be built
     */
    Optional<Location> rebuild(Bunker _bunker)
    {
        m_entrances.remove(_bunker.faction());
        Optional<Location> entrance = m_builder.build(_bunker);
        entrance.ifPresent(location -> m_entrances.put(_bunker.faction(), location.clone()));
        return entrance;
    }

    /**
     * Prepare the place of the next bunker once, so its first visit does not stop the server.
     *
     * @param _place the number of the place
     */
    void prepare(int _place)
    {
        if (m_prepared.add(_place))
        {
            m_builder.prepare(_place);
        }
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
     * Accept the visits again.
     *
     * @param _faction the number of the faction
     */
    void reopen(int _faction)
    {
        m_closed.remove(_faction);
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
