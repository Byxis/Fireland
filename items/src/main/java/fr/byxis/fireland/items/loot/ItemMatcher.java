package fr.byxis.fireland.items.loot;

import fr.byxis.fireland.items.ItemCatalog;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * Find the item of the catalog that replaces an item made before it. Both have the same name and the same material.
 */
public class ItemMatcher
{
    private final ItemCatalog m_catalog;
    private final Map<Look, List<ItemStack>> m_items;

    /**
     * Create the matcher. Every item is created once, so WeaponMechanics must be ready.
     *
     * @param _catalog the items of the game
     */
    public ItemMatcher(ItemCatalog _catalog)
    {
        this.m_catalog = _catalog;
        this.m_items = _catalog.ids().stream()
                .flatMap(id -> _catalog.create(id, 1).stream())
                .filter(ItemMatcher::isNamed)
                .collect(Collectors.groupingBy(Look::of));
    }

    /**
     * Check whether an item should be replaced.
     *
     * @param _item the item
     * @return true if it has its own name and the catalog does not recognize it
     */
    public boolean isOld(ItemStack _item)
    {
        return isNamed(_item) && m_catalog.identify(_item).isEmpty();
    }

    /**
     * Find the new version of an item.
     *
     * @param _item an old item
     * @return the same amount of the new item, or nothing if none or several ones have this name
     */
    public Optional<ItemStack> match(ItemStack _item)
    {
        List<ItemStack> items = m_items.getOrDefault(Look.of(_item), List.of());
        return items.size() == 1 ? Optional.of(items.getFirst().asQuantity(_item.getAmount())) : Optional.empty();
    }

    /**
     * Get the name of an item as plain text.
     *
     * @param _item an item with its own name
     * @return the name, without colors
     */
    public static String nameOf(ItemStack _item)
    {
        return PlainTextComponentSerializer.plainText().serialize(_item.getItemMeta().displayName());
    }

    private static boolean isNamed(ItemStack _item)
    {
        return _item.hasItemMeta() && _item.getItemMeta().hasDisplayName();
    }

    /**
     * What a player sees of an item. The spaces, the accents and the case of the name are ignored, because the same item
     * was written in several ways.
     */
    private record Look(Material material, String name)
    {
        private static Look of(ItemStack _item)
        {
            String name = Normalizer.normalize(nameOf(_item), Normalizer.Form.NFD).replaceAll("[^\\p{Alnum}]", "");
            return new Look(_item.getType(), name.toLowerCase(Locale.ROOT));
        }
    }
}
