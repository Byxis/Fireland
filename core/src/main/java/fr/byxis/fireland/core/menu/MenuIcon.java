package fr.byxis.fireland.core.menu;

import java.util.Arrays;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

/**
 * Build the items shown in a menu.
 */
public final class MenuIcon
{
    private MenuIcon()
    {
    }

    /**
     * Create an icon. The texts are not in italic, unless they ask for it. The game does not add its own lines, such as the
     * damage of a sword.
     *
     * @param _material the item
     * @param _name     the name
     * @param _lines    the lines under the name
     * @return the icon
     */
    public static ItemStack of(Material _material, Component _name, Component... _lines)
    {
        ItemStack icon = ItemStack.of(_material);
        icon.editMeta(meta ->
        {
            meta.displayName(withoutItalic(_name));
            meta.lore(Arrays.stream(_lines).map(MenuIcon::withoutItalic).toList());
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        });
        return icon;
    }

    private static Component withoutItalic(Component _text)
    {
        return _text.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
