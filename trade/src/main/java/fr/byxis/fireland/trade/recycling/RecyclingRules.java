package fr.byxis.fireland.trade.recycling;

import fr.byxis.fireland.items.ItemCategory;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.inventory.EquipmentSlot;

/**
 * What each item gives when it is recycled. A material that the recycler gives is never recycled, so that nothing can be
 * recycled into itself for ever. The yield of an item wins over the one of its place, for an armor, which wins
 * over the one of its category.
 *
 * @param categories the yields of each category
 * @param armors     the yields of each armor, by the place where it is worn
 * @param overrides  the yields of single items
 */
public record RecyclingRules(Map<ItemCategory, List<Yield>> categories, Map<EquipmentSlot, List<Yield>> armors,
        Map<String, List<Yield>> overrides)
{
    /**
     * Create the rules.
     */
    public RecyclingRules
    {
        categories = Map.copyOf(categories);
        armors = Map.copyOf(armors);
        overrides = Map.copyOf(overrides);
    }

    /**
     * Get what an item gives.
     *
     * @param _item     the identifier of the item
     * @param _category its category
     * @param _slot     where it is worn, which only matters for an armor
     * @return the yields, empty if the item cannot be recycled or is a material that the recycler gives
     */
    public List<Yield> yieldsOf(String _item, ItemCategory _category, EquipmentSlot _slot)
    {
        if (materials().contains(_item))
        {
            return List.of();
        }
        if (overrides.containsKey(_item))
        {
            return overrides.get(_item);
        }
        if (_category == ItemCategory.ARMOR)
        {
            return armors.getOrDefault(_slot, List.of());
        }
        return categories.getOrDefault(_category, List.of());
    }

    /**
     * Get every material that the recycler can give.
     *
     * @return the identifiers of the materials
     */
    public Set<String> materials()
    {
        return Stream.of(categories.values(), armors.values(), overrides.values())
                .flatMap(lists -> lists.stream().flatMap(List::stream))
                .map(Yield::material)
                .collect(Collectors.toSet());
    }

    /**
     * Get the items that have their own yield.
     *
     * @return the identifiers of the items
     */
    public Set<String> items()
    {
        return overrides.keySet();
    }
}
