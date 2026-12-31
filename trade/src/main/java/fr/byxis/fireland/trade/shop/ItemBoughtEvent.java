package fr.byxis.fireland.trade.shop;

import java.math.BigDecimal;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player bought an article of a shop.
 */
public class ItemBoughtEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final String m_shop;
    private final String m_article;
    private final int m_amount;
    private final BigDecimal m_price;
    private final Currency m_currency;

    /**
     * Create the event.
     *
     * @param _player   the player
     * @param _shop     the name of the shop
     * @param _article  the identifier of the item, or the permission
     * @param _amount   how many items, 1 for a permission
     * @param _price    what the player paid
     * @param _currency what it was paid with
     */
    public ItemBoughtEvent(Player _player, String _shop, String _article, int _amount, BigDecimal _price, Currency _currency)
    {
        super(_player);
        this.m_shop = _shop;
        this.m_article = _article;
        this.m_amount = _amount;
        this.m_price = _price;
        this.m_currency = _currency;
    }

    /**
     * Get the shop.
     *
     * @return the name of the shop
     */
    public String getShop()
    {
        return m_shop;
    }

    /**
     * Get what was traded.
     *
     * @return the identifier of the item, or the permission
     */
    public String getArticle()
    {
        return m_article;
    }

    /**
     * Get the number of items.
     *
     * @return how many items, 1 for a permission
     */
    public int getAmount()
    {
        return m_amount;
    }

    /**
     * Get the money or the tokens.
     *
     * @return what the player paid
     */
    public BigDecimal getPrice()
    {
        return m_price;
    }

    /**
     * Get what the article was paid with.
     *
     * @return the currency
     */
    public Currency getCurrency()
    {
        return m_currency;
    }

    @Override
    public HandlerList getHandlers()
    {
        return HANDLERS;
    }

    /**
     * Get the listeners of this event. The server needs this method.
     *
     * @return the listeners
     */
    public static HandlerList getHandlerList()
    {
        return HANDLERS;
    }
}
