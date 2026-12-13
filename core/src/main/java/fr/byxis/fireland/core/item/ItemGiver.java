package fr.byxis.fireland.core.item;

import java.util.Arrays;
import java.util.Collection;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Give items to a player, all of them or none.
 */
public final class ItemGiver
{
    private ItemGiver()
    {
    }

    /**
     * Check that there is enough space. Do it before a payment.
     *
     * @param _inventory the inventory of the player
     * @param _items     the items to add, whose amounts can be more than one stack
     * @return whether everything fits
     */
    public static boolean hasSpace(Inventory _inventory, Collection<ItemStack> _items)
    {
        ItemStack[] slots = Arrays.stream(_inventory.getStorageContents())
                .map(slot -> slot == null ? ItemStack.empty() : slot.clone())
                .toArray(ItemStack[]::new);
        return _items.stream().allMatch(item -> place(slots, item));
    }

    /**
     * Give items. If they do not all fit, nothing is given.
     *
     * @param _inventory the inventory of the player
     * @param _items     the items to add, whose amounts can be more than one stack
     * @return whether the items were given
     */
    public static boolean give(Inventory _inventory, Collection<ItemStack> _items)
    {
        if (!hasSpace(_inventory, _items))
        {
            return false;
        }
        _inventory.addItem(_items.stream().map(ItemStack::clone).toArray(ItemStack[]::new));
        return true;
    }

    private static boolean place(ItemStack[] _slots, ItemStack _item)
    {
        int remaining = _item.getAmount();
        for (ItemStack slot : Arrays.stream(_slots).filter(_item::isSimilar).toList())
        {
            int added = Math.clamp(_item.getMaxStackSize() - slot.getAmount(), 0, remaining);
            slot.add(added);
            remaining -= added;
        }
        for (int i = 0; i < _slots.length && remaining > 0; i++)
        {
            if (_slots[i].isEmpty())
            {
                int added = Math.min(_item.getMaxStackSize(), remaining);
                _slots[i] = _item.asQuantity(added);
                remaining -= added;
            }
        }
        return remaining == 0;
    }
}
