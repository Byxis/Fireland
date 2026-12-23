package fr.byxis.fireland.faction.event;

import fr.byxis.fireland.faction.Faction;
import org.bukkit.event.HandlerList;

/**
 * A player created a faction. The leader is its only member.
 */
public class FactionCreatedEvent extends FactionEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * Create the event.
     *
     * @param _faction the faction
     */
    public FactionCreatedEvent(Faction _faction)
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
