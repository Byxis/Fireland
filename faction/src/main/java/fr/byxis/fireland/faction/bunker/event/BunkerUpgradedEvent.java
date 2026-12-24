package fr.byxis.fireland.faction.bunker.event;

import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.event.FactionEvent;
import org.bukkit.event.HandlerList;

/**
 * The bunker of a faction has a new level.
 */
public class BunkerUpgradedEvent extends FactionEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final int m_level;

    /**
     * Create the event.
     *
     * @param _faction the faction that owns the bunker
     * @param _level   the new level of the bunker
     */
    public BunkerUpgradedEvent(Faction _faction, int _level)
    {
        super(_faction);
        this.m_level = _level;
    }

    /**
     * Get the new level.
     *
     * @return the level of the bunker
     */
    public int getLevel()
    {
        return m_level;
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
