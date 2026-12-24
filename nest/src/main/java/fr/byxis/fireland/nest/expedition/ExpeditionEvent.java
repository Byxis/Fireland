package fr.byxis.fireland.nest.expedition;

import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Nest;
import java.util.Set;
import java.util.UUID;
import org.bukkit.event.Event;

/**
 * Something happened to an expedition that has started.
 */
public abstract class ExpeditionEvent extends Event
{
    private final Nest m_nest;
    private final Difficulty m_difficulty;
    private final Set<UUID> m_players;

    /**
     * Create the event.
     *
     * @param _nest       the nest
     * @param _difficulty the difficulty
     * @param _players    the members at the start of the expedition
     */
    protected ExpeditionEvent(Nest _nest, Difficulty _difficulty, Set<UUID> _players)
    {
        this.m_nest = _nest;
        this.m_difficulty = _difficulty;
        this.m_players = Set.copyOf(_players);
    }

    /**
     * Get the nest.
     *
     * @return the nest, as its file was when the group arrived
     */
    public Nest getNest()
    {
        return m_nest;
    }

    /**
     * Get the difficulty.
     *
     * @return the difficulty
     */
    public Difficulty getDifficulty()
    {
        return m_difficulty;
    }

    /**
     * Get who started the expedition.
     *
     * @return the players, even those who died since
     */
    public Set<UUID> getPlayers()
    {
        return m_players;
    }
}
