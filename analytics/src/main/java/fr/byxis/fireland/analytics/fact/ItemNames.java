package fr.byxis.fireland.analytics.fact;

import java.util.Optional;
import java.util.function.Function;
import org.bukkit.inventory.ItemStack;

/**
 * Name an item in the facts: its identifier in the item catalog, or else its material. The catalog is given as a
 * function, so this module does not depend on the items module.
 */
public class ItemNames
{
    /** The name of an empty hand. */
    public static final String HAND = "hand";

    private final Function<ItemStack, Optional<String>> m_identify;

    /**
     * Create the names.
     *
     * @param _identify gives the identifier of an item of the catalog, or empty for any other item
     */
    public ItemNames(Function<ItemStack, Optional<String>> _identify)
    {
        this.m_identify = _identify;
    }

    /**
     * Name an item.
     *
     * @param _item the item, or null
     * @return its identifier, its material in lower case, or {@link #HAND} if there is no item
     */
    public String name(ItemStack _item)
    {
        if (_item == null || _item.isEmpty())
        {
            return HAND;
        }
        return m_identify.apply(_item).orElseGet(() -> _item.getType().getKey().getKey());
    }
}
