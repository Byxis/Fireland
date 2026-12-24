package fr.byxis.fireland.core.menu;

import java.util.HashMap;
import java.util.Map;
import java.util.function.ObjIntConsumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * A menu shown as a chest. Create a new one each time a player opens it. {@link MenuListener} recognizes it by this
 * object, never by its title.
 */
public class Menu implements InventoryHolder
{
    /** The number of slots in a row. */
    public static final int ROW_SIZE = 9;

    private final Inventory m_inventory;
    private final Map<Integer, MenuButton> m_buttons = new HashMap<>();
    private ObjIntConsumer<MenuClick> m_inventoryAction = (click, slot) ->
    {
    };

    /**
     * Create an empty menu.
     *
     * @param _title the title, in the language of the player
     * @param _rows  the number of rows, from 1 to 6
     */
    public Menu(Component _title, int _rows)
    {
        this.m_inventory = Bukkit.createInventory(this, _rows * ROW_SIZE, _title);
    }

    /**
     * Place a button, or replace the one already there. This also works while the menu is open.
     *
     * @param _slot   the place, from 0
     * @param _button the button
     * @throws IndexOutOfBoundsException if the place is outside the menu
     */
    public void set(int _slot, MenuButton _button)
    {
        if (_slot < 0 || _slot >= size())
        {
            throw new IndexOutOfBoundsException("The menu has no slot " + _slot);
        }
        m_inventory.setItem(_slot, _button.icon());
        m_buttons.put(_slot, _button);
    }

    /**
     * Choose what a click in the inventory of the player does, under the menu. Without it, such a click does nothing. The items
     * never move by themselves.
     *
     * @param _action receives the click and the slot of the inventory, with 0 to 8 for the hotbar
     */
    public void onInventoryClick(ObjIntConsumer<MenuClick> _action)
    {
        this.m_inventoryAction = _action;
    }

    /**
     * Show the menu.
     *
     * @param _player who sees it
     */
    public void open(Player _player)
    {
        _player.openInventory(m_inventory);
    }

    /**
     * Get the number of slots.
     *
     * @return the size of the menu
     */
    public int size()
    {
        return m_inventory.getSize();
    }

    @Override
    public Inventory getInventory()
    {
        return m_inventory;
    }

    void click(int _slot, MenuClick _click)
    {
        MenuButton button = m_buttons.get(_slot);
        if (button != null)
        {
            button.action().accept(_click);
        }
    }

    void clickInventory(int _slot, MenuClick _click)
    {
        m_inventoryAction.accept(_click, _slot);
    }
}
