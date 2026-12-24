package fr.byxis.fireland.hub.moderation.sheet;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.inventory.ItemStack;

/**
 * An inventory in memory, for the tests. This class contains no test.
 */
class MemoryItems implements Belongings
{
    private final ItemStack[] m_items = new ItemStack[SheetLayout.INVENTORY_SIZE];
    private final Set<Integer> m_unreadable = new HashSet<>();

    /**
     * Create an empty inventory.
     */
    MemoryItems()
    {
        Arrays.fill(m_items, ItemStack.empty());
    }

    /**
     * Make a slot unreadable.
     *
     * @param _slot the slot
     */
    void hide(int _slot)
    {
        m_unreadable.add(_slot);
    }

    /**
     * Put the same item in every place, without the armor and the left hand.
     *
     * @param _item the item
     */
    void fill(ItemStack _item)
    {
        Arrays.setAll(m_items, slot -> slot < 36 ? _item.clone() : m_items[slot]);
    }

    /**
     * Count every item.
     *
     * @return the sum of the quantities
     */
    int count()
    {
        return Arrays.stream(m_items).filter(item -> !item.isEmpty()).mapToInt(ItemStack::getAmount).sum();
    }

    @Override
    public ItemStack at(int _slot)
    {
        return m_items[_slot].clone();
    }

    @Override
    public void set(int _slot, ItemStack _item)
    {
        m_items[_slot] = _item;
    }

    @Override
    public boolean isReadable(int _slot)
    {
        return !m_unreadable.contains(_slot);
    }
}
