package fr.byxis.fireland.hub.menu;

import fr.byxis.fireland.core.menu.MenuIcon;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

/**
 * Create the items under a drawing: the player only sees their name, under the mouse.
 */
public final class InvisibleIcon
{
    private static final NamespacedKey MODEL = new NamespacedKey("fireland", "empty");

    private InvisibleIcon()
    {
    }

    /**
     * Create an item without image, for a player who has the resource pack.
     *
     * @param _name the name to show
     * @return the item
     */
    public static ItemStack of(Component _name)
    {
        ItemStack icon = MenuIcon.of(Material.PAPER, _name);
        icon.editMeta(meta -> meta.setItemModel(MODEL));
        return icon;
    }
}
