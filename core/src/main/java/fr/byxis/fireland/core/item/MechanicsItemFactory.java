package fr.byxis.fireland.core.item;

import java.util.Optional;
import org.bukkit.inventory.ItemStack;

/**
 * Create the items of WeaponMechanics. The tests replace it, because that plugin only runs on a real server.
 */
@FunctionalInterface
public interface MechanicsItemFactory
{
    /**
     * Create one unit of an item.
     *
     * @param _item the item
     * @return a new item, or nothing if the plugin is missing or does not know it
     */
    Optional<ItemStack> create(MechanicsItem _item);
}
