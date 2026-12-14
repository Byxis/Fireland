package fr.byxis.fireland.economy.booster;

import org.bukkit.event.HandlerList;

/**
 * A booster does not bring its bonus any more.
 */
public class BoosterEndedEvent extends BoosterEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * Create the event.
     *
     * @param _booster the booster that ends
     */
    public BoosterEndedEvent(Booster _booster)
    {
        super(_booster);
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
