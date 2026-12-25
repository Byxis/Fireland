package fr.byxis.fireland.hub.moderation.sheet;

import org.bukkit.inventory.ItemStack;

/**
 * The inventory of somebody, connected or not, with the slots of the game: 0 to 35 for the items, 36 to 39 for the armor from
 * the feet, and 40 for the left hand.
 */
interface Belongings
{
    /**
     * Read a slot.
     *
     * @param _slot the slot
     * @return a copy of the item, which is empty if the slot is
     */
    ItemStack at(int _slot);

    /**
     * Replace the item of a slot.
     *
     * @param _slot the slot
     * @param _item the new item, or an empty one
     */
    void set(int _slot, ItemStack _item);

    /**
     * Tell if the content of a slot is known. The others must not change.
     *
     * @param _slot the slot
     * @return whether the item can be read
     */
    boolean isReadable(int _slot);
}
