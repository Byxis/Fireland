package fr.byxis.fireland.trade.shop;

/**
 * An item of the catalog, bought and sold with money.
 *
 * @param item     the identifier of the item
 * @param amount   how many items one purchase gives
 * @param price    the price of one purchase
 * @param sell     what one item is bought back for
 * @param isHidden whether the menu leaves it out
 */
public record ItemArticle(String item, int amount, int price, int sell, boolean isHidden) implements Article
{
    /**
     * Create an article.
     *
     * @throws IllegalArgumentException if a number is negative, if the amount is zero, or if it is bought back above its price
     */
    public ItemArticle
    {
        if (amount < 1 || price < 0 || sell < 0 || sell > price)
        {
            throw new IllegalArgumentException("The article " + item + " cannot cost " + price + " for " + amount
                    + " and be bought back " + sell);
        }
    }

    @Override
    public Currency currency()
    {
        return Currency.MONEY;
    }
}
