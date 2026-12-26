package fr.byxis.fireland.core.menu;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

/**
 * Build the items shown in a menu.
 */
public final class MenuIcon
{
    private MenuIcon()
    {
    }

    /**
     * Create an icon. The texts are not in italic, unless they ask for it. A line without a color is gray, because the dark purple
     * of the game is hard to read. The game does not add its own lines, such as the damage of a sword.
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
            meta.lore(linesOf(_lines));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        });
        return icon;
    }

    /**
     * Create an icon with the head of a player.
     *
     * @param _owner the player, connected or not
     * @param _name  the name
     * @param _lines the lines under the name
     * @return the icon
     */
    public static ItemStack head(UUID _owner, Component _name, Component... _lines)
    {
        ItemStack icon = of(Material.PLAYER_HEAD, _name, _lines);
        icon.editMeta(SkullMeta.class, meta -> meta.setOwningPlayer(Bukkit.getOfflinePlayer(_owner)));
        return icon;
    }

    /**
     * Show an item of the game as an icon, with its own name.
     *
     * @param _item  the item, which is not changed
     * @param _lines the lines that replace its description
     * @return the icon
     */
    public static ItemStack withLines(ItemStack _item, Component... _lines)
    {
        ItemStack icon = _item.clone();
        icon.editMeta(meta -> meta.lore(linesOf(_lines)));
        return icon;
    }

    private static List<Component> linesOf(Component... _lines)
    {
        return Arrays.stream(_lines).map(line -> withoutItalic(line).colorIfAbsent(NamedTextColor.GRAY)).toList();
    }

    private static Component withoutItalic(Component _text)
    {
        return _text.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
