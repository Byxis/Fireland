package fr.byxis.fireland.hub.moderation.sheet;

import java.util.Optional;
import org.bukkit.inventory.ItemStack;

/**
 * What {@link SheetItems} asks to the sheet around it.
 */
interface ItemDesk
{
    /**
     * Tell why the items of the player cannot change now.
     *
     * @return empty, unless the player has just left, has just connected or is dead
     */
    Optional<SheetMessage> refusal();

    /**
     * Prepare an item of the player that a click is about to move.
     *
     * @param _item the item, which may change
     */
    void release(ItemStack _item);

    /**
     * Tell the moderator why nothing moved.
     *
     * @param _reason the reason
     */
    void refuse(SheetMessage _reason);

    /**
     * Show the items of the player again.
     */
    void refresh();
}
