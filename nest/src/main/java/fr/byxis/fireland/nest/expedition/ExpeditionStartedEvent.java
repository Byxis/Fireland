package fr.byxis.fireland.nest.expedition;

import org.bukkit.event.HandlerList;

/**
 * A group started an expedition.
 */
public class ExpeditionStartedEvent extends ExpeditionEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * Create the event.
     *
     * @param _expedition the expedition
     */
    ExpeditionStartedEvent(Expedition _expedition)
    {
        super(_expedition.nest().id(), _expedition.difficulty().orElseThrow(), _expedition.participants());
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
