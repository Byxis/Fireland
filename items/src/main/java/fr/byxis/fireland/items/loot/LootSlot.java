package fr.byxis.fireland.items.loot;

import org.bukkit.inventory.ItemStack;

/**
 * The place of one item in a {@link LootTable}.
 */
interface LootSlot
{
    /**
     * Get the item.
     *
     * @return the item that a player can find
     */
    ItemStack item();

    /**
     * Change the item and keep the rest, such as its probability.
     *
     * @param _item the new item
     */
    void replace(ItemStack _item);
}
