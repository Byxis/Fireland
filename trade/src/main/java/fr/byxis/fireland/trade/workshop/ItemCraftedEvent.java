package fr.byxis.fireland.trade.workshop;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player took an item of the workshop. A broken item counts for the learning, but not for the quests.
 */
public class ItemCraftedEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final String m_item;
    private final boolean m_isBroken;

    /**
     * Create the event.
     *
     * @param _player the player
     * @param _item   the identifier of the item of the recipe
     * @param _isBroken whether the item broke
     */
    public ItemCraftedEvent(Player _player, String _item, boolean _isBroken)
    {
        super(_player);
        this.m_item = _item;
        this.m_isBroken = _isBroken;
    }

    /**
     * Get the item of the recipe.
     *
     * @return its identifier
     */
    public String getItem()
    {
        return m_item;
    }

    /**
     * Tell if the item broke, in which case the player got nothing.
     *
     * @return whether the item broke
     */
    public boolean isBroken()
    {
        return m_isBroken;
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
