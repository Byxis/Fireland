package fr.byxis.fireland.survival.stealth;

import fr.byxis.fireland.items.CustomItem;
import fr.byxis.fireland.items.CustomItemProvider;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The shipped settings, and a catalog with the two suits, a lamp that is on and the eye of the abysses.
 */
final class StealthFixture
{
    static final StealthSettings SETTINGS = StealthSettings.from(YamlConfiguration.loadConfiguration(new InputStreamReader(
            StealthFixture.class.getClassLoader().getResourceAsStream("stealth.yml"), StandardCharsets.UTF_8)));

    private static final Map<String, Material> ITEMS = Map.of(
            "ghillie_helmet", Material.GOLDEN_HELMET,
            "ghillie_chestplate", Material.GOLDEN_CHESTPLATE,
            "ghillie_leggings", Material.GOLDEN_LEGGINGS,
            "ghillie_boots", Material.GOLDEN_BOOTS,
            "snow_ghillie_helmet", Material.GOLDEN_HELMET,
            "snow_ghillie_chestplate", Material.GOLDEN_CHESTPLATE,
            "snow_ghillie_leggings", Material.GOLDEN_LEGGINGS,
            "snow_ghillie_boots", Material.GOLDEN_BOOTS,
            "flashlight", Material.END_ROD,
            "abyss_eye", Material.PRISMARINE_CRYSTALS);

    private StealthFixture()
    {
    }

    static ItemCatalog catalog()
    {
        Map<String, CustomItem> items = ITEMS.entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey, item -> new CustomItem(item.getValue(), 0, 1, Component.text(item.getKey()), List.of())));
        Map<String, ItemCategory> categories = ITEMS.keySet().stream()
                .collect(Collectors.toMap(id -> id, id -> ItemCategory.ARMOR));
        return new ItemCatalog(categories, List.of(new CustomItemProvider(items, Logger.getAnonymousLogger())));
    }
}
