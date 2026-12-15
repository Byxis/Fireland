package fr.byxis.fireland.progression.nation;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player chose a nation, which can be the neutral one.
 */
public class NationChangedEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final Nation m_previousNation;
    private final Nation m_nation;

    /**
     * Create the event.
     *
     * @param _player         the player
     * @param _previousNation the nation before
     * @param _nation         the new nation
     */
    public NationChangedEvent(Player _player, Nation _previousNation, Nation _nation)
    {
        super(_player);
        this.m_previousNation = _previousNation;
        this.m_nation = _nation;
    }

    /**
     * Get the nation before.
     *
     * @return the nation before
     */
    public Nation getPreviousNation()
    {
        return m_previousNation;
    }

    /**
     * Get the new nation.
     *
     * @return the new nation
     */
    public Nation getNation()
    {
        return m_nation;
    }

    @Override
    public HandlerList getHandlers()
    {
        return HANDLERS;
    }

    /**
     * Get the handlers, as Bukkit needs it.
     *
     * @return the handlers
     */
    public static HandlerList getHandlerList()
    {
        return HANDLERS;
    }
}
