package fr.byxis.fireland.survival.backpack;

import fr.byxis.fireland.core.menu.MenuStorage;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * An open backpack. There is a single one for each number, whoever looks at it, so an item inside is never copied. The slots
 * around the places hold a glass pane, because the game only shows whole rows.
 */
final class Backpack implements MenuStorage
{
    private static final int ROW_SIZE = 9;

    private final UUID m_number;
    private final int m_places;
    private final boolean m_isBelt;
    private final int m_firstSlot;
    private final Inventory m_inventory;
    private UUID m_holder;

    /**
     * Open a backpack, with enough places for its items even if the settings give fewer now.
     *
     * @param _number the number of the backpack
     * @param _holder the last player who opened it
     * @param _places how many places it has
     * @param _isBelt whether it only accepts ammunition
     * @param _items  the items, one for each place
     * @param _title  the title
     */
    Backpack(UUID _number, UUID _holder, int _places, boolean _isBelt, ItemStack[] _items, Component _title)
    {
        this.m_number = _number;
        this.m_holder = _holder;
        this.m_places = Math.max(_places, countUsed(_items));
        this.m_isBelt = _isBelt;
        this.m_firstSlot = Math.max(0, (ROW_SIZE - m_places) / 2);
        this.m_inventory = Bukkit.createInventory(this, Math.ceilDiv(m_places, ROW_SIZE) * ROW_SIZE, _title);
        ItemStack border = createBorder();
        for (int slot = 0; slot < m_inventory.getSize(); slot++)
        {
            int place = slot - m_firstSlot;
            if (isBorder(slot))
            {
                m_inventory.setItem(slot, border);
            }
            else if (place < _items.length)
            {
                m_inventory.setItem(slot, _items[place]);
            }
        }
    }

    private static int countUsed(ItemStack[] _items)
    {
        return IntStream.range(0, _items.length).filter(place -> _items[place] != null && !_items[place].isEmpty())
                .map(place -> place + 1).max().orElse(0);
    }

    private static ItemStack createBorder()
    {
        ItemStack border = ItemStack.of(Material.LIGHT_GRAY_STAINED_GLASS_PANE);
        border.editMeta(meta -> meta.setHideTooltip(true));
        return border;
    }

    UUID number()
    {
        return m_number;
    }

    UUID holder()
    {
        return m_holder;
    }

    void setHolder(UUID _holder)
    {
        this.m_holder = _holder;
    }

    int places()
    {
        return m_places;
    }

    boolean isBelt()
    {
        return m_isBelt;
    }

    boolean isBorder(int _slot)
    {
        return _slot < m_firstSlot || _slot >= m_firstSlot + m_places;
    }

    List<ItemStack> content()
    {
        return Arrays.stream(items()).filter(item -> !item.isEmpty()).toList();
    }

    /**
     * Get the items as they are now.
     *
     * @return the items, one for each place, empty when there is none
     */
    ItemStack[] items()
    {
        return IntStream.range(m_firstSlot, m_firstSlot + m_places).mapToObj(m_inventory::getItem)
                .map(item -> item == null ? ItemStack.empty() : item).toArray(ItemStack[]::new);
    }

    @Override
    public Inventory getInventory()
    {
        return m_inventory;
    }
}
