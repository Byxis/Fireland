package fr.byxis.fireland.survival.combat;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player entered combat. The hits that make it last longer are not announced.
 */
public class CombatStartedEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * Create the event.
     *
     * @param _player the player
     */
    public CombatStartedEvent(Player _player)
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
