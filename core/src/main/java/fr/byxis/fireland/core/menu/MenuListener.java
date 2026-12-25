package fr.byxis.fireland.core.menu;

import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.Executor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/**
 * Run the buttons of every menu. While a menu is open, the player can sort their own inventory, but no item goes into the menu nor
 * out of it.
 */
public class MenuListener implements Listener
{
    /** A double click is left out, because the game sends it after two normal clicks. */
    private static final Set<ClickType> BUTTON_CLICKS = EnumSet.of(ClickType.LEFT, ClickType.RIGHT,
            ClickType.SHIFT_LEFT, ClickType.SHIFT_RIGHT);

    private final Executor m_nextTick;

    /**
     * Create the listener.
     *
     * @param _nextTick runs a task on the main thread at the next tick, because the game does not support opening or
     *                  closing an inventory during a click
     */
    public MenuListener(Executor _nextTick)
    {
        this.m_nextTick = _nextTick;
    }

    /**
     * Block a click on the menu, then run the button under it at the next tick, if the menu is still open. Any other click sorts the
     * inventory of the player.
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
        if (!menu.getInventory().equals(_event.getClickedInventory()))
        {
            OwnInventory.click(_event);
            return;
        }
        _event.setCancelled(true);
        if (BUTTON_CLICKS.contains(_event.getClick()) && _event.getWhoClicked() instanceof Player player)
        {
            int slot = _event.getSlot();
            MenuClick click = new MenuClick(player, _event.getClick());
            m_nextTick.execute(() -> run(menu, slot, click));
        }
    }

    /**
     * Block an item spread over several slots, unless they are all in the inventory of the player.
     *
     * @param _event the drag
     */
    @EventHandler
    public void onDrag(InventoryDragEvent _event)
    {
        if (_event.getView().getTopInventory().getHolder() instanceof Menu && !OwnInventory.contains(_event))
        {
            _event.setCancelled(true);
        }
    }

    private static void run(Menu _menu, int _slot, MenuClick _click)
    {
        if (_menu.getInventory().getViewers().contains(_click.player()))
        {
            OwnInventory.putBackCursor(_click.player());
            _menu.click(_slot, _click);
        }
    }
}
