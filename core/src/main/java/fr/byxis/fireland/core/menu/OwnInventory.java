package fr.byxis.fireland.core.menu;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Let a player sort their own inventory under a menu. Nothing goes from the menu to the player, nor from the player to the menu.
 */
final class OwnInventory
{
    /** The clicks that only touch the clicked slot, the cursor, the hotbar and the left hand. */
    private static final Set<ClickType> SAFE_CLICKS = EnumSet.of(ClickType.LEFT, ClickType.RIGHT, ClickType.NUMBER_KEY,
            ClickType.SWAP_OFFHAND, ClickType.DROP, ClickType.CONTROL_DROP, ClickType.MIDDLE, ClickType.CREATIVE,
            ClickType.WINDOW_BORDER_LEFT, ClickType.WINDOW_BORDER_RIGHT);
    private static final int HOTBAR_SIZE = 9;
    private static final int SIZE = 36;

    private OwnInventory()
    {
    }

    /**
     * Answer a click outside the menu. The game does a safe click itself. With Shift, the game would move the item into the menu, so
     * the item goes to the other part of the inventory here.
     *
     * @param _event the click, on the inventory of the player or outside the window
     */
    static void click(InventoryClickEvent _event)
    {
        if (_event.isCancelled() || SAFE_CLICKS.contains(_event.getClick()) || isSafeGathering(_event))
        {
            return;
        }
        _event.setCancelled(true);
        if (_event.isShiftClick() && _event.getClickedInventory() != null)
        {
            moveAcross(_event.getClickedInventory(), _event.getSlot());
        }
    }

    /**
     * Tell if an item is spread only over the inventory of the player.
     *
     * @param _event the drag
     * @return false if a slot of the menu is touched
     */
    static boolean contains(InventoryDragEvent _event)
    {
        int menuSize = _event.getView().getTopInventory().getSize();
        return _event.getRawSlots().stream().allMatch(slot -> slot >= menuSize);
    }

    /**
     * Put the item of the cursor back in the inventory, so that it does not fall if a button opens another menu or gives an item.
     * What does not fit stays on the cursor.
     *
     * @param _player who holds the item
     */
    static void putBackCursor(HumanEntity _player)
    {
        ItemStack held = _player.getItemOnCursor();
        if (!held.isEmpty())
        {
            _player.setItemOnCursor(_player.getInventory().addItem(held.clone()).values().stream().findFirst()
                    .orElseGet(ItemStack::empty));
        }
    }

    /**
     * Tell if a double click only gathers items of the player. The game gathers the ones of the menu too, so no icon may have the same
     * material.
     *
     * @param _event the click
     * @return true if the click is a double click that touches no icon
     */
    private static boolean isSafeGathering(InventoryClickEvent _event)
    {
        return _event.getClick() == ClickType.DOUBLE_CLICK
                && !_event.getView().getTopInventory().contains(_event.getCursor().getType());
    }

    private static void moveAcross(Inventory _inventory, int _slot)
    {
        ItemStack moved = itemIn(_inventory, _slot);
        int first = _slot < HOTBAR_SIZE ? HOTBAR_SIZE : 0;
        int end = _slot < HOTBAR_SIZE ? SIZE : HOTBAR_SIZE;
        IntStream.range(first, end).filter(slot -> itemIn(_inventory, slot).isSimilar(moved))
                .forEach(slot -> pour(_inventory, moved, slot));
        IntStream.range(first, end).filter(slot -> itemIn(_inventory, slot).isEmpty()).limit(1)
                .forEach(slot -> pour(_inventory, moved, slot));
        _inventory.setItem(_slot, moved);
    }

    private static void pour(Inventory _inventory, ItemStack _moved, int _slot)
    {
        int present = itemIn(_inventory, _slot).getAmount();
        int poured = Math.clamp(_moved.getMaxStackSize() - present, 0, _moved.getAmount());
        if (poured > 0)
        {
            _inventory.setItem(_slot, _moved.asQuantity(present + poured));
            _moved.subtract(poured);
        }
    }

    private static ItemStack itemIn(Inventory _inventory, int _slot)
    {
        return Objects.requireNonNullElseGet(_inventory.getItem(_slot), ItemStack::empty).clone();
    }
}
