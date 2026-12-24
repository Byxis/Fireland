package fr.byxis.fireland.core.menu;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

/**
 * An item model of the resource pack, made for the buttons that every menu shares.
 */
public enum MenuModel
{
    /** Nothing, to leave a slot of the drawing visible while its button still works. */
    EMPTY("empty"),
    /** The red button that closes the menu. */
    CLOSE("menu_close"),
    /** The button that opens the previous menu. */
    BACK("menu_back"),
    /** The arrow to the page before. */
    PREVIOUS_PAGE("menu_previous"),
    /** The arrow to the page after. */
    NEXT_PAGE("menu_next");

    private final NamespacedKey m_key;

    MenuModel(String _name)
    {
        this.m_key = new NamespacedKey("fireland", _name);
    }

    /**
     * Get the name of the model in the resource pack.
     *
     * @return the key
     */
    NamespacedKey key()
    {
        return m_key;
    }

    /**
     * Give this look to an item.
     *
     * @param _icon the item, which is not changed
     * @return the item with this look, for a player who has the resource pack
     */
    public ItemStack on(ItemStack _icon)
    {
        ItemStack drawn = _icon.clone();
        drawn.editMeta(meta -> meta.setItemModel(m_key));
        return drawn;
    }
}
