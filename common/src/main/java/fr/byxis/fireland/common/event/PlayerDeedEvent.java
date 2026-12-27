package fr.byxis.fireland.common.event;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player did or lived something. It is published on the main thread, each time it happens.
 */
public class PlayerDeedEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final Deed m_deed;

    /**
     * Create the event.
     *
     * @param _player the player
     * @param _deed   what they did
     */
    public PlayerDeedEvent(Player _player, Deed _deed)
    {
        super(_player);
        this.m_deed = _deed;
    }

    /**
     * Get what the player did.
     *
     * @return the deed
     */
    public Deed getDeed()
    {
        return m_deed;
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
