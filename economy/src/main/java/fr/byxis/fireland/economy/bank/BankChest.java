package fr.byxis.fireland.economy.bank;

import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * A chest of a bank, opened by its owner. It contains only their items, never a button. The slots after the unlocked
 * ones exist only to take back what they still contain.
 */
public class BankChest implements InventoryHolder
{
    /** The number of slots of a full chest. */
    public static final int SIZE = 54;
    /** The number of chests of the best bank, with the bonus of the best rank. */
    public static final int MAXIMUM = 4;

    private static final int ROW_SIZE = 9;

    private final UUID m_owner;
    private final int m_number;
    private final int m_unlocked;
    private final Inventory m_inventory;

    /**
     * Create the chest, as large as its unlocked slots and its items need.
     *
     * @param _owner    the player
     * @param _number   the number of the chest, from 0
     * @param _unlocked how many slots can receive items
     * @param _items    the items of the bank by slot, counted from the first chest
     * @param _title    the title
     */
    BankChest(UUID _owner, int _number, int _unlocked, Map<Integer, ItemStack> _items, Component _title)
    {
        this.m_owner = _owner;
        this.m_number = _number;
        this.m_unlocked = _unlocked;
        int size = Math.max(_unlocked, countUsed(_number, _items));
        this.m_inventory = Bukkit.createInventory(this, Math.ceilDiv(size, ROW_SIZE) * ROW_SIZE, _title);
        _items.forEach((slot, item) ->
        {
            if (slot / SIZE == _number)
            {
                m_inventory.setItem(slot % SIZE, item);
            }
        });
    }

    /**
     * Find how many slots a chest needs to show its items.
     *
     * @param _number the number of the chest, from 0
     * @param _items  the items of the bank by slot, counted from the first chest
     * @return the number of slots, zero if the chest is empty
     */
    static int countUsed(int _number, Map<Integer, ItemStack> _items)
    {
        return _items.keySet().stream().filter(slot -> slot / SIZE == _number)
                .mapToInt(slot -> slot % SIZE + 1).max().orElse(0);
    }

    UUID owner()
    {
        return m_owner;
    }

    int number()
    {
        return m_number;
    }

    boolean isLocked(int _slot)
    {
        return _slot >= m_unlocked && _slot < m_inventory.getSize();
    }

    boolean hasLockedSlots()
    {
        return m_unlocked < m_inventory.getSize();
    }

    /**
     * Get the items as they are now.
     *
     * @return the items by slot, counted from the first chest
     */
    Map<Integer, ItemStack> items()
    {
        Map<Integer, ItemStack> items = new TreeMap<>();
        for (int slot = 0; slot < m_inventory.getSize(); slot++)
        {
            ItemStack item = m_inventory.getItem(slot);
            if (item != null && !item.isEmpty())
            {
                items.put(m_number * SIZE + slot, item);
            }
        }
        return items;
    }

    @Override
    public Inventory getInventory()
    {
        return m_inventory;
    }
}
