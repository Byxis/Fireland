package fr.byxis.fireland.core.menu;

import java.util.function.Consumer;
import org.bukkit.inventory.ItemStack;

/**
 * A button of a menu.
 *
 * @param icon   what the player sees
 * @param action what a click does. It must check again that the player is allowed to do it
 */
public record MenuButton(ItemStack icon, Consumer<MenuClick> action)
{
    /**
     * Create an icon that does nothing.
     *
     * @param _icon what the player sees
     * @return the button
     */
    public static MenuButton decoration(ItemStack _icon)
    {
        return new MenuButton(_icon, click ->
        {
        });
    }
}
