package fr.byxis.fireland.nest.expedition;

import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Nest;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import org.bukkit.event.HandlerList;

/**
 * An expedition ended without success: everybody died or left, the time is over, or the staff closed the nest.
 */
public class ExpeditionLostEvent extends ExpeditionEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final Duration m_duration;

    /**
     * Create the event.
     *
     * @param _nest       the nest
     * @param _difficulty the difficulty
     * @param _players    the members at the start of the expedition
     * @param _duration   the time since the start
     */
    public ExpeditionLostEvent(Nest _nest, Difficulty _difficulty, Set<UUID> _players, Duration _duration)
    {
        super(_nest, _difficulty, _players);
        this.m_duration = _duration;
    }

    /**
     * Get the time since the start.
     *
     * @return the duration
     */
    public Duration getDuration()
    {
        return m_duration;
    }

    @Override
    public HandlerList getHandlers()
    {
        return HANDLERS;
    }

    /**
     * Get the listeners of this event. The server needs this method.
     *
     * @return the listeners
     */
    public static HandlerList getHandlerList()
    {
        return HANDLERS;
    }
}
