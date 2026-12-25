package fr.byxis.fireland.survival.screen;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import java.util.Optional;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Tell the game of a player that they wear an item with an image, in a slot that no inventory shows. The server never owns this item,
 * so it can neither be taken, dropped nor saved.
 */
public class EquipmentScreen implements Screen
{
    @Override
    public void show(Player _player, ScreenLayer _layer, Optional<Key> _image)
    {
        _player.sendEquipmentChange(_player, _layer.slot(),
                _image.map(image -> carrying(_layer, image)).orElseGet(ItemStack::empty));
    }

    private static ItemStack carrying(ScreenLayer _layer, Key _image)
    {
        ItemStack item = ItemStack.of(Material.PAPER);
        item.setData(DataComponentTypes.EQUIPPABLE, Equippable.equippable(_layer.slot()).cameraOverlay(_image).build());
        return item;
    }
}
