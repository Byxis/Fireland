package fr.byxis.fireland.world.stash;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player dug a stash, and what it hid is on the ground.
 */
public class StashDugEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final String m_find;

    /**
     * Create the event.
     *
     * @param _player who dug
     * @param _find   the name of the find
     */
    public StashDugEvent(Player _player, String _find)
    {
        super(_player);
        this.m_find = _find;
    }

    /**
     * Get what the stash hid.
     *
     * @return the name of the find in {@code stashes.yml}
     */
    public String getFind()
    {
        return m_find;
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
