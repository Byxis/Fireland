package fr.byxis.fireland.survival.screen;

import java.util.Optional;
import net.kyori.adventure.key.Key;
import org.bukkit.entity.Player;

/**
 * Draws images over the view of a player.
 */
@FunctionalInterface
public interface Screen
{
    /**
     * Replace the image of a layer.
     *
     * @param _player the player, the only one who sees it
     * @param _layer  the layer
     * @param _image  the texture, or empty to draw nothing
     */
    void show(Player _player, ScreenLayer _layer, Optional<Key> _image);
}
