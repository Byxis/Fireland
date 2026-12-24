package fr.byxis.fireland.world.stash;

import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.items.ItemProvider;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * A catalog where each item is a material of the game. This class contains no test.
 */
final class TestItems
{
    private TestItems()
    {
    }

    static ItemCatalog catalog(Map<String, Material> _items, String... _missing)
    {
        Map<String, ItemCategory> categories = new HashMap<>();
        _items.keySet().forEach(id -> categories.put(id, ItemCategory.JUNK));
        List.of(_missing).forEach(id -> categories.put(id, ItemCategory.FIREARM));
        return new ItemCatalog(categories, List.of(new Materials(_items)));
    }

    private record Materials(Map<String, Material> items) implements ItemProvider
    {
        @Override
        public Optional<ItemStack> create(String _id)
        {
            return Optional.ofNullable(items.get(_id)).map(ItemStack::new);
        }

        @Override
        public Optional<String> identify(ItemStack _item)
        {
            return items.entrySet().stream()
                    .filter(entry -> entry.getValue() == _item.getType())
                    .map(Map.Entry::getKey)
                    .findFirst();
        }
    }
}
