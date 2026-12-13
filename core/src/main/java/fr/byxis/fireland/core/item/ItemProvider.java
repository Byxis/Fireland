package fr.byxis.fireland.core.item;

import java.util.Optional;
import org.bukkit.inventory.ItemStack;

/**
 * One source of items, such as Fireland itself or WeaponMechanics.
 */
public interface ItemProvider
{
    /**
     * Create one unit of an item.
     *
     * @param _id the identifier
     * @return a new item, or nothing if this source does not have it
     */
    Optional<ItemStack> create(String _id);

    /**
     * Recognize an item by its hidden data, never by its name.
     *
     * @param _item the item
     * @return its identifier, or nothing if it does not come from this source
     */
    Optional<String> identify(ItemStack _item);
}
