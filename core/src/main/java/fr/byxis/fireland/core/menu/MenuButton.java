package fr.byxis.fireland.core.menu;

import java.util.function.Consumer;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * A button of a menu.
 *
 * @param icon   what the player sees
 * @param action what a click does. It must check again that the player is allowed to do it
 * @param model  its look in a drawn menu, or null to keep the icon
 */
public record MenuButton(ItemStack icon, Consumer<MenuClick> action, @Nullable MenuModel model)
{
    /**
     * Create a button that looks the same in every menu.
     *
     * @param _icon   what the player sees
     * @param _action what a click does. It must check again that the player is allowed to do it
     */
    public MenuButton(ItemStack _icon, Consumer<MenuClick> _action)
    {
        this(_icon, _action, null);
    }

    /**
     * Create an icon that does nothing.
     *
     * @param _icon what the player sees
     * @return the button
     */
    public static MenuButton decoration(ItemStack _icon)
    {
        return decoration(_icon, null);
    }

    /**
     * Create an icon that does nothing, with its look in a drawn menu.
     *
     * @param _icon  what the player sees
     * @param _model its look in a drawn menu, or null to keep the icon
     * @return the button
     */
    public static MenuButton decoration(ItemStack _icon, @Nullable MenuModel _model)
    {
        return new MenuButton(_icon, click ->
        {
        }, _model);
    }

    /**
     * Get what a player with the resource pack sees.
     *
     * @return the icon, with its model if it has one
     */
    ItemStack drawnIcon()
    {
        return model == null ? icon : model.on(icon);
    }
}
