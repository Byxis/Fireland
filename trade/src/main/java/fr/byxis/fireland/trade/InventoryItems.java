package fr.byxis.fireland.trade;

import fr.byxis.fireland.items.ItemCatalog;
import java.util.Arrays;
import java.util.Objects;
import org.bukkit.inventory.ItemStack;

/**
 * Count and take the items of the catalog in the slots of an inventory, recognized by their identifier.
 */
public final class InventoryItems
{
    private final ItemCatalog m_catalog;

    /**
     * Create the helper.
     *
     * @param _catalog the catalog that recognizes the items
     */
    public InventoryItems(ItemCatalog _catalog)
    {
        this.m_catalog = _catalog;
    }

    /**
     * Count an item.
     *
     * @param _slots the slots, empty ones as null
     * @param _item  the identifier of the item
     * @return how many there are
     */
    public int count(ItemStack[] _slots, String _item)
    {
        return Arrays.stream(_slots)
                .filter(Objects::nonNull)
                .filter(slot -> isItem(slot, _item))
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    /**
     * Take up to a number of an item from the slots, which are changed in place.
     *
     * @param _slots  the slots, empty ones as null
     * @param _item   the identifier of the item
     * @param _wanted the most to take
     * @return how many were taken
     */
    public int take(ItemStack[] _slots, String _item, int _wanted)
    {
        int taken = 0;
        for (int slot = 0; slot < _slots.length && taken < _wanted; slot++)
        {
            ItemStack item = _slots[slot];
            if (item != null && isItem(item, _item))
            {
                int removed = Math.min(_wanted - taken, item.getAmount());
                taken += removed;
                _slots[slot] = item.getAmount() == removed ? null : item.asQuantity(item.getAmount() - removed);
            }
        }
        return taken;
    }

    private boolean isItem(ItemStack _slot, String _item)
    {
        return m_catalog.identify(_slot).filter(_item::equals).isPresent();
    }
}
