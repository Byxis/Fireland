package fr.byxis.fireland.trade.shop;

import java.math.BigDecimal;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player sold items back to a shop.
 */
public class ItemSoldEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final String m_shop;
    private final String m_article;
    private final int m_amount;
    private final BigDecimal m_price;

    /**
     * Create the event.
     *
     * @param _player   the player
     * @param _shop     the name of the shop
     * @param _article  the identifier of the item
     * @param _amount   how many items were sold
     * @param _price    the money given
     */
    public ItemSoldEvent(Player _player, String _shop, String _article, int _amount, BigDecimal _price)
    {
        super(_player);
        this.m_shop = _shop;
        this.m_article = _article;
        this.m_amount = _amount;
        this.m_price = _price;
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
     * @return the identifier of the item
     */
    public String getArticle()
    {
        return m_article;
    }

    /**
     * Get the number of items.
     *
     * @return how many items were sold
     */
    public int getAmount()
    {
        return m_amount;
    }

    /**
     * Get the money or the tokens.
     *
     * @return the money given
     */
    public BigDecimal getPrice()
    {
        return m_price;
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
