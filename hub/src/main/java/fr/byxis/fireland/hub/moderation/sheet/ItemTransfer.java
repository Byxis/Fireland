package fr.byxis.fireland.hub.moderation.sheet;

import org.bukkit.inventory.ItemStack;

/**
 * Moves items from an inventory to another one, without creating nor losing any.
 */
final class ItemTransfer
{
    private static final int STORAGE_SIZE = 36;

    private ItemTransfer()
    {
    }

    /**
     * Move items to the first places that accept them: the stacks of the same item first, then the empty slots, never the
     * armor. If only a part fits, only this part moves.
     *
     * @param _from   who loses the items
     * @param _slot   the slot of the items
     * @param _amount how many to move, at most
     * @param _to     who receives them
     * @return how many moved, 0 if nothing fits
     */
    static int move(Belongings _from, int _slot, int _amount, Belongings _to)
    {
        ItemStack source = _from.at(_slot);
        int wanted = Math.min(_amount, source.getAmount());
        int moved = wanted - add(source, wanted, _to);
        if (moved > 0)
        {
            _from.set(_slot, withAmount(source, source.getAmount() - moved));
        }
        return moved;
    }

    /**
     * Add items to the first places that accept them, in the same order.
     *
     * @param _item   the item, whatever its amount
     * @param _amount how many to add
     * @param _to     who receives them
     * @return how many did not fit
     */
    static int add(ItemStack _item, int _amount, Belongings _to)
    {
        return put(_to, _item, put(_to, _item, _amount, false), true);
    }

    private static int put(Belongings _to, ItemStack _item, int _amount, boolean _isInEmptySlots)
    {
        int left = _amount;
        for (int slot = 0; slot < STORAGE_SIZE && left > 0; slot++)
        {
            ItemStack current = _to.at(slot);
            boolean isPlace = _isInEmptySlots ? current.isEmpty() : current.isSimilar(_item);
            int free = _item.getMaxStackSize() - amountOf(current);
            if (isPlace && free > 0 && _to.isReadable(slot))
            {
                int added = Math.min(left, free);
                _to.set(slot, withAmount(_item, _item.getMaxStackSize() - free + added));
                left -= added;
            }
        }
        return left;
    }

    /**
     * Count the items of a slot.
     *
     * @param _item the item, or an empty one
     * @return the amount, 0 if the slot is empty
     */
    static int amountOf(ItemStack _item)
    {
        return _item.isEmpty() ? 0 : _item.getAmount();
    }

    /**
     * Copy an item with another amount.
     *
     * @param _item   the item
     * @param _amount the amount, which can be 0
     * @return the copy, or an empty item
     */
    static ItemStack withAmount(ItemStack _item, int _amount)
    {
        return _amount == 0 ? ItemStack.empty() : _item.asQuantity(_amount);
    }
}
