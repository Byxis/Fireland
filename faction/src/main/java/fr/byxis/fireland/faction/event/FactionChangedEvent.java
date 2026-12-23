package fr.byxis.fireland.faction.event;

import fr.byxis.fireland.faction.Faction;
import org.bukkit.event.HandlerList;

/**
 * The name, the color, the level or the friendly fire of a faction changed.
 */
public class FactionChangedEvent extends FactionEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final Faction m_before;

    /**
     * Create the event.
     *
     * @param _before  the faction before
     * @param _faction the faction now
     */
    public FactionChangedEvent(Faction _before, Faction _faction)
    {
        super(_faction);
        this.m_before = _before;
    }

    /**
     * Get what the faction was.
     *
     * @return the faction before the change
     */
    public Faction getBefore()
    {
        return m_before;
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
