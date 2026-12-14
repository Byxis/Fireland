package fr.byxis.fireland.economy.booster;

import org.bukkit.event.HandlerList;

/**
 * A booster starts to bring its bonus.
 */
public class BoosterStartedEvent extends BoosterEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * Create the event.
     *
     * @param _booster the booster that starts
     */
    public BoosterStartedEvent(Booster _booster)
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
