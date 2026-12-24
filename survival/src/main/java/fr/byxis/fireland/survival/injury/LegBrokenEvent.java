package fr.byxis.fireland.survival.injury;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player broke a leg.
 */
public class LegBrokenEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * Create the event.
     *
     * @param _player the player
     */
    public LegBrokenEvent(Player _player)
    {
        super(_player);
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
