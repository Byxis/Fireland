package fr.byxis.fireland.hub.moderation.sheet;

import java.util.OptionalInt;

/**
 * Where each slot of an inventory is in a sheet: the same order as in the game, then the armor from the head to the feet, then
 * the left hand.
 */
public final class SheetLayout
{
    /** The number of slots of the inventory of a player, with the armor and the left hand. */
    public static final int INVENTORY_SIZE = 41;

    private static final int HOTBAR_SIZE = 9;
    private static final int STORAGE_SIZE = 36;
    private static final int HELMET = 39;
    private static final int ARMOR_SIZE = 4;

    private SheetLayout()
    {
    }

    /**
     * Find the slot of the inventory that a slot of the sheet shows.
     *
     * @param _slot the slot of the sheet, from the top left
     * @return the slot of the inventory, or empty if it is a button
     */
    public static OptionalInt inventorySlot(int _slot)
    {
        if (_slot < 0 || _slot >= INVENTORY_SIZE)
        {
            return OptionalInt.empty();
        }
        if (_slot < STORAGE_SIZE)
        {
            return OptionalInt.of((_slot + HOTBAR_SIZE) % STORAGE_SIZE);
        }
        int armor = _slot - STORAGE_SIZE;
        return OptionalInt.of(armor < ARMOR_SIZE ? HELMET - armor : _slot);
    }
}
