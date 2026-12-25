package fr.byxis.fireland.core.menu;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

/**
 * An item model of the resource pack, made for the buttons of the drawn menus.
 *
 * @param name its name in the {@code menu} folder of the pack
 */
public record MenuModel(String name)
{
    /** Nothing, to leave a slot of the drawing visible while its button still works. */
    public static final MenuModel EMPTY = new MenuModel("empty");
    /** The red button that closes the menu. */
    public static final MenuModel CLOSE = new MenuModel("close");
    /** The button that opens the previous menu. */
    public static final MenuModel BACK = new MenuModel("back");
    /** The arrow to the page before. */
    public static final MenuModel PREVIOUS_PAGE = new MenuModel("previous");
    /** The arrow to the page after. */
    public static final MenuModel NEXT_PAGE = new MenuModel("next");
    /** A padlock, for what the player cannot use yet. */
    public static final MenuModel LOCK = new MenuModel("lock");
    /** A check mark, for what the player already has. */
    public static final MenuModel DONE = new MenuModel("done");
    /** An empty box, for what the player can choose. */
    public static final MenuModel UNCHOSEN = new MenuModel("unchosen");

    /**
     * Give this look to an item.
     *
     * @param _icon the item, which is not changed
     * @return the item with this look, for a player who has the resource pack
     */
    public ItemStack on(ItemStack _icon)
    {
        ItemStack drawn = _icon.clone();
        drawn.editMeta(meta -> meta.setItemModel(new NamespacedKey("fireland", "menu/" + name)));
        return drawn;
    }
}
