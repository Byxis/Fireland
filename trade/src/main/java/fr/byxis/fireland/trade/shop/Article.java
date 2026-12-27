package fr.byxis.fireland.trade.shop;

/**
 * Something that a shop sells.
 */
public sealed interface Article permits ItemArticle, PermissionArticle
{
    /**
     * Get what the article is paid with.
     *
     * @return the currency
     */
    Currency currency();

    /**
     * Get the price written in the file, before any discount.
     *
     * @return the price, zero or more
     */
    int price();

    /**
     * Tell if the menu leaves the article out. It cannot be bought then.
     *
     * @return whether it is hidden
     */
    boolean isHidden();
}
