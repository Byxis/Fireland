package fr.byxis.fireland.nest.expedition;

import java.time.Duration;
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
     * @param _expedition the expedition
     * @param _duration   the time since the start
     */
    ExpeditionLostEvent(Expedition _expedition, Duration _duration)
    {
        super(_expedition.nest().id(), _expedition.difficulty().orElseThrow(), _expedition.participants());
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
