package fr.byxis.fireland.faction.event;

import fr.byxis.fireland.faction.Faction;
import org.bukkit.event.HandlerList;

/**
 * A faction no longer exists. A {@link MemberLeftEvent} follows for each player who was in it.
 */
public class FactionDisbandedEvent extends FactionEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * Create the event.
     *
     * @param _faction the faction as it was
     */
    public FactionDisbandedEvent(Faction _faction)
    {
        super(_faction);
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
