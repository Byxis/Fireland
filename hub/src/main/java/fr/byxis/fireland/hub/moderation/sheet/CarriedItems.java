package fr.byxis.fireland.hub.moderation.sheet;

import java.util.Objects;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The inventory of a connected player.
 *
 * @param player the player
 */
record CarriedItems(Player player) implements Belongings
{
    @Override
    public ItemStack at(int _slot)
    {
        return Objects.requireNonNullElseGet(player.getInventory().getItem(_slot), ItemStack::empty).clone();
    }

    @Override
    public void set(int _slot, ItemStack _item)
    {
        player.getInventory().setItem(_slot, _item);
    }

    @Override
    public boolean isReadable(int _slot)
    {
        return true;
    }
}
