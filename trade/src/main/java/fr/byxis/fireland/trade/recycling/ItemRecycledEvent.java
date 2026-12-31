package fr.byxis.fireland.trade.recycling;

import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player recycled items into materials.
 */
public class ItemRecycledEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final Map<String, Integer> m_items;
    private final Map<String, Integer> m_materials;

    /**
     * Create the event.
     *
     * @param _player    the player
     * @param _items     how many of each item were destroyed
     * @param _materials how many of each material were given
     */
    public ItemRecycledEvent(Player _player, Map<String, Integer> _items, Map<String, Integer> _materials)
    {
        super(_player);
        this.m_items = Map.copyOf(_items);
        this.m_materials = Map.copyOf(_materials);
    }

    /**
     * Get the items destroyed.
     *
     * @return how many of each item, by identifier
     */
    public Map<String, Integer> getItems()
    {
        return m_items;
    }

    /**
     * Get the materials given.
     *
     * @return how many of each material, by identifier
     */
    public Map<String, Integer> getMaterials()
    {
        return m_materials;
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
