package fr.byxis.fireland.trade.shop;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Calculate the prices for one player. Only the items of a shop that has a side change, and an item is never bought back
 * above 80 % of what the player pays for it. The prices are whole, because the drawn menus write only digits, and a half
 * goes to the nearest even number, so that the rounding favors nobody.
 */
public final class PriceCalculator
{
    /** The share of its price that an item is bought back for, at most. */
    public static final int MAXIMUM_RESALE_PERCENT = 80;

    private static final int WHOLE = 100;

    private PriceCalculator()
    {
    }

    /**
     * Get the price of an article for a player.
     *
     * @param _side    the side of the shop
     * @param _article the article
     * @param _percent the share of the price that the player pays in a shop of this side, 100 without change
     * @return the price, whole
     */
    public static BigDecimal price(Side _side, Article _article, int _percent)
    {
        BigDecimal price = BigDecimal.valueOf(_article.price());
        if (_side == Side.NEUTRAL || !(_article instanceof ItemArticle))
        {
            return price;
        }
        return percentOf(price, _percent);
    }

    /**
     * Get the prices of an item for a player.
     *
     * @param _side    the side of the shop
     * @param _article the item
     * @param _percent the share of the price that the player pays in a shop of this side, 100 without change
     * @return the price to buy it and the price to sell it back
     */
    public static Quote quote(Side _side, ItemArticle _article, int _percent)
    {
        BigDecimal buy = price(_side, _article, _percent);
        BigDecimal sell = BigDecimal.valueOf(_article.sell());
        return new Quote(buy, sell.min(percentOf(buy, MAXIMUM_RESALE_PERCENT)));
    }

    private static BigDecimal percentOf(BigDecimal _price, int _percent)
    {
        return _price.multiply(BigDecimal.valueOf(_percent)).divide(BigDecimal.valueOf(WHOLE), 0, RoundingMode.HALF_EVEN);
    }
}
