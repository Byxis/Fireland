package fr.byxis.fireland.hub.moderation.sheet;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import java.util.List;
import java.util.OptionalInt;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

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
    private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST,
            EquipmentSlot.HEAD);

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

    /**
     * Tell how many items a slot of an inventory accepts. As in the game, a slot of the armor only takes one piece made for it.
     *
     * @param _slot the slot of the inventory
     * @param _item the item
     * @return the greatest amount, or 0 if the item does not go there
     */
    static int limitOf(int _slot, ItemStack _item)
    {
        int armor = _slot - STORAGE_SIZE;
        if (armor < 0 || armor >= ARMOR_SIZE)
        {
            return _item.getMaxStackSize();
        }
        Equippable equippable = _item.getData(DataComponentTypes.EQUIPPABLE);
        return equippable != null && equippable.slot() == ARMOR.get(armor) ? 1 : 0;
    }
}
