package fr.byxis.fireland.core.menu;

import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;

/**
 * Draw every menu and every {@link MenuStorage} for the players with the resource pack, and run the buttons. While a menu is
 * open, no item can move, even in the inventory of the player.
 */
public class MenuListener implements Listener
{
    /** A double click is left out, because the game sends it after two normal clicks. */
    private static final Set<ClickType> BUTTON_CLICKS = EnumSet.of(ClickType.LEFT, ClickType.RIGHT,
            ClickType.SHIFT_LEFT, ClickType.SHIFT_RIGHT);

    private final Executor m_nextTick;
    private final Predicate<Player> m_hasPack;

    /**
     * Create the listener.
     *
     * @param _nextTick runs a task on the main thread at the next tick, because the game does not support opening or
     *                  closing an inventory during a click
     * @param _hasPack  tells if a player loaded the resource pack
     */
    public MenuListener(Executor _nextTick, Predicate<Player> _hasPack)
    {
        this.m_nextTick = _nextTick;
        this.m_hasPack = _hasPack;
    }

    /**
     * Draw the menu or the storage before the player sees it. The others keep the plain chest.
     *
     * @param _event the opening
     */
    @EventHandler
    public void onOpen(InventoryOpenEvent _event)
    {
        if (!(_event.getPlayer() instanceof Player player) || !m_hasPack.test(player))
        {
            return;
        }
        Component title = _event.getView().title();
        if (_event.getInventory().getHolder() instanceof Menu menu)
        {
            menu.draw();
            _event.titleOverride(menu.drawnTitle(title));
        }
        else if (_event.getInventory().getHolder() instanceof MenuStorage)
        {
            _event.titleOverride(new StoragePanel(_event.getInventory().getSize() / Menu.ROW_SIZE).behind(title));
        }
    }

    /**
     * Block the click, then run what it does at the next tick, if the menu is still open: the button under it, or the action of the
     * menu for the inventory of the player.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(InventoryClickEvent _event)
    {
        if (!(_event.getView().getTopInventory().getHolder() instanceof Menu menu))
        {
            return;
        }
        _event.setCancelled(true);
        Inventory clicked = _event.getClickedInventory();
        if (clicked != null && BUTTON_CLICKS.contains(_event.getClick()) && _event.getWhoClicked() instanceof Player player)
        {
            int slot = _event.getSlot();
            MenuClick click = new MenuClick(player, _event.getClick());
            boolean isInMenu = menu.getInventory().equals(clicked);
            m_nextTick.execute(() -> run(menu, click, () ->
            {
                if (isInMenu)
                {
                    menu.click(slot, click);
                }
                else
                {
                    menu.clickInventory(slot, click);
                }
            }));
        }
    }

    /**
     * Block an item spread over several slots.
     *
     * @param _event the drag
     */
    @EventHandler
    public void onDrag(InventoryDragEvent _event)
    {
        if (_event.getView().getTopInventory().getHolder() instanceof Menu)
        {
            _event.setCancelled(true);
        }
    }

    private static void run(Menu _menu, MenuClick _click, Runnable _action)
    {
        if (_menu.getInventory().getViewers().contains(_click.player()))
        {
            _action.run();
        }
    }
}
