package fr.byxis.fireland.trade.shop;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.trade.TradeMessage;
import java.util.Arrays;
import java.util.Optional;
import org.bukkit.Material;

/**
 * The shops that share the menu of the cosmetic merchant, one tab each, from left to right.
 */
public enum CosmeticTab
{
    /** The skins of the weapons that the staff puts on sale. */
    WEAPONS("skin", "cosmetic_weapons", Material.NETHERITE_HOE, TradeMessage.COSMETICS_WEAPONS),
    /** The looks of the bunkers. */
    BUNKER("bunker_skin", "cosmetic_bunker", Material.STONE_BRICKS, TradeMessage.COSMETICS_BUNKER),
    /** The familiars. */
    PETS("pets", "cosmetic_pets", Material.WOLF_SPAWN_EGG, TradeMessage.COSMETICS_PETS);

    private final String m_shop;
    private final String m_drawing;
    private final Material m_icon;
    private final MessageKey m_label;

    CosmeticTab(String _shop, String _drawing, Material _icon, MessageKey _label)
    {
        this.m_shop = _shop;
        this.m_drawing = _drawing;
        this.m_icon = _icon;
        this.m_label = _label;
    }

    /**
     * Find the tab of a shop.
     *
     * @param _shop the name of the shop
     * @return the tab, empty if the shop is not one of the cosmetic merchant
     */
    public static Optional<CosmeticTab> of(String _shop)
    {
        return Arrays.stream(values()).filter(tab -> tab.m_shop.equals(_shop)).findFirst();
    }

    /**
     * Get the shop of the tab.
     *
     * @return its name in {@code shops.yml}
     */
    public String shop()
    {
        return m_shop;
    }

    /**
     * Get the drawing of the menu with this tab open.
     *
     * @return its name in the resource pack
     */
    public String drawing()
    {
        return m_drawing;
    }

    /**
     * Get the item that shows the tab in a plain chest.
     *
     * @return the material
     */
    public Material icon()
    {
        return m_icon;
    }

    /**
     * Get the name of the tab.
     *
     * @return the text
     */
    public MessageKey label()
    {
        return m_label;
    }
}
