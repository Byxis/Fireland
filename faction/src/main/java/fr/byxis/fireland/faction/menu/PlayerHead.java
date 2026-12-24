package fr.byxis.fireland.faction.menu;

import fr.byxis.fireland.core.menu.MenuIcon;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

/**
 * The icon that shows a player in a menu.
 */
public final class PlayerHead
{
    private PlayerHead()
    {
    }

    /**
     * Create an icon with the head of a player.
     *
     * @param _owner the player, connected or not
     * @param _name  the name of the icon
     * @param _lines the lines under the name
     * @return the icon
     */
    public static ItemStack of(UUID _owner, Component _name, Component... _lines)
    {
        ItemStack icon = MenuIcon.of(Material.PLAYER_HEAD, _name, _lines);
        icon.editMeta(SkullMeta.class, meta -> meta.setOwningPlayer(Bukkit.getOfflinePlayer(_owner)));
        return icon;
    }
}
