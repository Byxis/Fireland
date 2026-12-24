package fr.byxis.fireland.core.menu;

import java.util.HashMap;
import java.util.List;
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
    private final MenuBackground m_background;
    private final Map<Integer, MenuButton> m_plain = new HashMap<>();
    private final Map<Integer, MenuButton> m_drawn = new HashMap<>();
    private boolean m_isDrawn;
    private ObjIntConsumer<MenuClick> m_inventoryAction = (click, slot) ->
    {
    };

    /**
     * Create an empty menu with the common panel.
     *
     * @param _title the title, in the language of the player
     * @param _rows  the number of rows, from 1 to 6
     */
    public Menu(Component _title, int _rows)
    {
        this(_title, _rows, new MenuPanel(_rows, List.of()));
    }

    /**
     * Create an empty menu with its own background.
     *
     * @param _title      the title, in the language of the player
     * @param _rows       the number of rows, from 1 to 6
     * @param _background what a player with the resource pack sees behind the buttons
     */
    public Menu(Component _title, int _rows, MenuBackground _background)
    {
        this.m_background = _background;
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
        put(m_plain, _slot, _button);
        put(m_drawn, _slot, _button);
    }

    /**
     * Place a button that has a card in the drawn menu. The whole card is the button, and shows only its model, or its
     * icon if the card asks for it.
     *
     * @param _slot   the place in the plain chest, from 0
     * @param _card   the place in the drawn menu
     * @param _button the button
     * @throws IndexOutOfBoundsException if a place is outside the menu
     */
    public void set(int _slot, MenuCard _card, MenuButton _button)
    {
        put(m_plain, _slot, _button);
        for (int slot : _card.slots())
        {
            boolean isShown = slot == _card.modelSlot() && (_card.hasItem() || _button.model() != null);
            put(m_drawn, slot, isShown ? _button : new MenuButton(_button.icon(), _button.action(), MenuModel.EMPTY));
        }
    }

    private void put(Map<Integer, MenuButton> _buttons, int _slot, MenuButton _button)
    {
        if (_slot < 0 || _slot >= size())
        {
            throw new IndexOutOfBoundsException("The menu has no slot " + _slot);
        }
        _buttons.put(_slot, _button);
        if (m_isDrawn && _buttons == m_drawn)
        {
            m_inventory.setItem(_slot, _button.drawnIcon());
        }
        else if (!m_isDrawn && _buttons == m_plain)
        {
            m_inventory.setItem(_slot, _button.icon());
        }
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

    /**
     * Change the plain chest to the drawn menu, for the buttons placed later too.
     */
    void draw()
    {
        m_isDrawn = true;
        m_inventory.clear();
        m_drawn.forEach((slot, button) -> m_inventory.setItem(slot, button.drawnIcon()));
    }

    /**
     * Get the title for a player with the resource pack.
     *
     * @param _title the plain title
     * @return the title that draws the menu
     */
    Component drawnTitle(Component _title)
    {
        return m_background.behind(_title);
    }

    /**
     * Get the buttons of the drawn menu.
     *
     * @return each button with its slot
     */
    Map<Integer, MenuButton> drawnButtons()
    {
        return Map.copyOf(m_drawn);
    }

    void click(int _slot, MenuClick _click)
    {
        MenuButton button = (m_isDrawn ? m_drawn : m_plain).get(_slot);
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
