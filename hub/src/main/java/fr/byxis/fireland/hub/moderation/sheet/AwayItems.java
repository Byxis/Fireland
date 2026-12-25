package fr.byxis.fireland.hub.moderation.sheet;

import java.util.UUID;
import org.bukkit.inventory.ItemStack;

/**
 * The inventory of a player who is not connected: what their file says, with the changes that wait for them.
 *
 * @param owner   the player
 * @param saved   the content of their file
 * @param changes the changes that wait
 */
record AwayItems(UUID owner, AwayPlayer saved, AwayChanges changes) implements Belongings
{
    @Override
    public ItemStack at(int _slot)
    {
        return changes.read(owner, _slot, saved.items().get(_slot));
    }

    @Override
    public void set(int _slot, ItemStack _item)
    {
        changes.write(owner, _slot, saved.items().get(_slot), _item);
    }

    @Override
    public boolean isReadable(int _slot)
    {
        return !saved.unreadable().contains(_slot) && changes.isReadable(owner, _slot);
    }
}
