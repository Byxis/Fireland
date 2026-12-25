package fr.byxis.fireland.survival.equipment;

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
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * The shipped settings, and a catalog with the objects of the equipment.
 */
final class EquipmentFixture
{
    static final EquipmentSettings SETTINGS = EquipmentSettings.from(YamlConfiguration.loadConfiguration(new InputStreamReader(
            EquipmentFixture.class.getClassLoader().getResourceAsStream("equipment.yml"), StandardCharsets.UTF_8)));

    private static final Map<String, Material> ITEMS = Map.of(
            "flashlight", Material.RABBIT_HIDE,
            "battery", Material.INK_SAC,
            "night_vision_goggles", Material.RED_DYE,
            "parachute", Material.POPPY,
            "compass", Material.COMPASS,
            "weapon_repair_kit", Material.IRON_INGOT);

    private EquipmentFixture()
    {
    }

    static ItemCatalog catalog()
    {
        Map<String, CustomItem> items = ITEMS.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                item -> new CustomItem(item.getValue(), 0, item.getValue().getMaxStackSize(), Component.text(item.getKey()), List.of())));
        Map<String, ItemCategory> categories = ITEMS.keySet().stream()
                .collect(Collectors.toMap(id -> id, id -> ItemCategory.EQUIPMENT));
        return new ItemCatalog(categories, List.of(new CustomItemProvider(items, Logger.getAnonymousLogger())));
    }

    static ItemStack create(String _id)
    {
        return catalog().create(_id, 1).orElseThrow();
    }

    static PlayerInteractEvent click(Player _player, EquipmentSlot _hand, Action _action)
    {
        return new PlayerInteractEvent(_player, _action, _player.getInventory().getItem(_hand), null, BlockFace.SELF, _hand);
    }

    static PlayerInteractEvent rightClick(Player _player)
    {
        return click(_player, EquipmentSlot.HAND, Action.RIGHT_CLICK_AIR);
    }
}
