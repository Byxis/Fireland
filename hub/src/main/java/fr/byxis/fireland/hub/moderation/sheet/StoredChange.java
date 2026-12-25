package fr.byxis.fireland.hub.moderation.sheet;

import java.util.UUID;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * A change in the form of the database.
 *
 * @param player the player
 * @param slot   the slot of their inventory
 * @param before the bytes of the item that must be there, or null for an empty slot
 * @param after  the bytes of the item that replaces it, or null for an empty slot
 */
record StoredChange(UUID player, int slot, byte @Nullable [] before, byte @Nullable [] after)
{
    /**
     * Prepare a change for the database.
     *
     * @param _change the change
     * @return its stored form
     */
    static StoredChange of(AwayChange _change)
    {
        return new StoredChange(_change.player(), _change.slot(), write(_change.before()), write(_change.after()));
    }

    /**
     * Read the items.
     *
     * @return the change
     * @throws RuntimeException if the server cannot read an item
     */
    AwayChange read()
    {
        return new AwayChange(player, slot, read(before), read(after));
    }

    private static byte @Nullable [] write(ItemStack _item)
    {
        return _item.isEmpty() ? null : _item.serializeAsBytes();
    }

    private static ItemStack read(byte @Nullable [] _item)
    {
        return _item == null ? ItemStack.empty() : ItemStack.deserializeBytes(_item);
    }
}
