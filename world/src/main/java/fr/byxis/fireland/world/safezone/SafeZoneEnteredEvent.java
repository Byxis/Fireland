package fr.byxis.fireland.world.safezone;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player entered a safe zone, from outside or from another one that touches it.
 */
public class SafeZoneEnteredEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final String m_zone;

    /**
     * Create the event.
     *
     * @param _player the player
     * @param _zone   the name of the region
     */
    public SafeZoneEnteredEvent(Player _player, String _zone)
    {
        super(_player);
        this.m_zone = _zone;
    }

    /**
     * Get the safe zone.
     *
     * @return the name of the region
     */
    public String getZone()
    {
        return m_zone;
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
