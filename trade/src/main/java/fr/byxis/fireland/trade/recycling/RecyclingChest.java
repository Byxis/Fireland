package fr.byxis.fireland.trade.recycling;

import fr.byxis.fireland.core.menu.MenuStorage;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * The chest of the recycler. The player puts items in it, and they are recycled when it closes.
 */
public class RecyclingChest implements MenuStorage
{
    /** The number of slots. */
    public static final int SIZE = 45;

    private final Inventory m_inventory;

    /**
     * Create an empty chest.
     *
     * @param _title the title, which tells to close it to recycle
     */
    public RecyclingChest(Component _title)
    {
        this.m_inventory = Bukkit.createInventory(this, SIZE, _title);
    }

    /**
     * Take every item out of the chest.
     *
     * @return the items, which the chest no longer holds
     */
    public List<ItemStack> empty()
    {
        List<ItemStack> items = Arrays.stream(m_inventory.getContents()).filter(Objects::nonNull)
                .filter(item -> !item.isEmpty()).toList();
        m_inventory.clear();
        return items;
    }

    @Override
    public Inventory getInventory()
    {
        return m_inventory;
    }
}
