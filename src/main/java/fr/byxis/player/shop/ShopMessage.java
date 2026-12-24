package fr.byxis.player.shop;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the shops.
 */
public enum ShopMessage implements MessageKey
{
    /** The player bought an item. */
    BOUGHT("shop.bought"),
    /** The player bought a skin. */
    BOUGHT_SKIN("shop.bought-skin"),
    /** The player already has the skin. */
    OWNED("shop.owned"),
    /** The staff stopped the sale while the player looked at the shop. */
    NO_LONGER_SOLD("shop.no-longer-sold"),
    /** The player sold items. */
    SOLD("shop.sold"),
    /** The player cannot pay. */
    NOT_ENOUGH("shop.not-enough"),
    /** The player does not carry the item. */
    NOTHING_TO_SELL("shop.nothing-to-sell");

    private final String m_path;

    ShopMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
