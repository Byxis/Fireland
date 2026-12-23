package fr.byxis.fireland.faction.bunker;

import java.util.Map;
import java.util.TreeMap;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

/**
 * A chest of a bunker. There is only one inventory for each chest, whoever opens it, and its slots only hold items.
 */
public class BunkerChest implements InventoryHolder
{
    private static final int SIZE = 54;

    private final Inventory m_inventory;
    private boolean m_isTouched;

    /**
     * Create the inventory.
     *
     * @param _number the number of the chest
     * @param _items  the stored items, by slot
     */
    BunkerChest(int _number, Map<Integer, byte[]> _items)
    {
        this.m_inventory = Bukkit.createInventory(this, SIZE,
                Component.translatable("container.chest").append(Component.text(" " + _number)));
        _items.forEach((slot, item) -> m_inventory.setItem(slot, ItemStack.deserializeBytes(item)));
    }

    /**
     * Tell whether a player looks at a chest of a bunker, where the backpacks are allowed.
     *
     * @param _view what the player has open
     * @return true for a chest of a bunker
     */
    public static boolean isOpenIn(InventoryView _view)
    {
        return _view.getTopInventory().getHolder() instanceof BunkerChest;
    }

    /**
     * Remember that somebody can change the items.
     */
    void touch()
    {
        m_isTouched = true;
    }

    /**
     * Tell whether the items may differ from the last call of this method.
     *
     * @return true if somebody opened the chest since then, or still has it open
     */
    boolean takeTouched()
    {
        boolean isTouched = m_isTouched;
        m_isTouched = !m_inventory.getViewers().isEmpty();
        return isTouched;
    }

    /**
     * Get the items in a form that can be stored.
     *
     * @return the items, by slot, without the empty slots
     */
    Map<Integer, byte[]> contents()
    {
        Map<Integer, byte[]> items = new TreeMap<>();
        for (int slot = 0; slot < SIZE; slot++)
        {
            ItemStack item = m_inventory.getItem(slot);
            if (item != null && !item.isEmpty())
            {
                items.put(slot, item.serializeAsBytes());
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
