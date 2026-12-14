package fr.byxis.fireland.progression.level;

import java.util.Optional;
import org.bukkit.inventory.ItemStack;

/**
 * Creates the item of a reward.
 */
@FunctionalInterface
public interface ItemSource
{
    /**
     * Create one item.
     *
     * @param _id its identifier
     * @return the item, or nothing if it cannot be created now
     */
    Optional<ItemStack> create(String _id);
}
