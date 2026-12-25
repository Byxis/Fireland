package fr.byxis.fireland.hub.moderation.sheet;

import java.util.Collection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * What the sheets need to know about the backpacks.
 */
public interface BackpackDesk
{
    /**
     * Show to a moderator the first backpack among some items.
     *
     * @param _moderator the moderator
     * @param _items     what a player carries
     */
    void inspect(Player _moderator, Collection<ItemStack> _items);

    /**
     * Close a backpack that its player looks at, before it leaves their inventory.
     *
     * @param _player   the player
     * @param _backpack any item. Nothing happens if it is not the open backpack
     */
    void close(Player _player, ItemStack _backpack);
}
