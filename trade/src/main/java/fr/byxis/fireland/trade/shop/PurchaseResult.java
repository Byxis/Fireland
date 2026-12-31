package fr.byxis.fireland.trade.shop;

/**
 * How a purchase ended.
 */
public enum PurchaseResult
{
    /** Paid and given. */
    BOUGHT,
    /** The player does not have the level of the shop. */
    LOCKED,
    /** The article is hidden, or the item cannot be created. Nothing was paid. */
    UNAVAILABLE,
    /** The player already owns the permission. */
    OWNED,
    /** The inventory cannot hold the item. */
    NO_SPACE,
    /** The player does not have the money. */
    NOT_ENOUGH_MONEY,
    /** The price went up since the menu was drawn. Nothing was paid. */
    PRICE_CHANGED
}
