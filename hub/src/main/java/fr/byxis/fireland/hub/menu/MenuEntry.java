package fr.byxis.fireland.hub.menu;

import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.message.MessageKey;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * A button of the main menu.
 *
 * @param slot   its place in the plain menu, from 0
 * @param card   its place in the drawn menu
 * @param name   its name
 * @param icon   makes the icon for a player, from the name in their language
 * @param action what a click does
 */
public record MenuEntry(int slot, MenuCard card, MessageKey name, BiFunction<Player, Component, ItemStack> icon,
                        Consumer<Player> action)
{
    /**
     * Create a button with the same icon for everyone.
     *
     * @param _slot     its place in the plain menu, from 0
     * @param _card     its place in the drawn menu
     * @param _name     its name
     * @param _material its icon
     * @param _action   what a click does
     * @return the button
     */
    public static MenuEntry of(int _slot, MenuCard _card, MessageKey _name, Material _material,
                               Consumer<Player> _action)
    {
        return new MenuEntry(_slot, _card, _name, (player, name) -> MenuIcon.of(_material, name), _action);
    }
}
