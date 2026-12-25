package fr.byxis.fireland.core.menu;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/**
 * The part of a menu where a player moves real items, like in a chest. The game itself never moves them, because every click and
 * every drag of a menu is cancelled: this object changes the inventories and the cursor.
 */
public interface MenuItems
{
    /**
     * Answer a click, during its event. Do not open nor close an inventory here.
     *
     * @param _event the click, anywhere in the window
     * @return whether the click is done, or false if a button of the menu must answer it
     */
    boolean click(InventoryClickEvent _event);

    /**
     * Spread the item of the cursor over several slots, at the tick after the event, because the game gives back the cursor that it
     * had before.
     *
     * @param _event the drag
     */
    void drag(InventoryDragEvent _event);

    /**
     * Put away the item of the cursor, before the menu closes.
     */
    void close();
}
