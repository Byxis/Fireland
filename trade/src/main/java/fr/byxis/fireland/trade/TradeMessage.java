package fr.byxis.fireland.trade;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the trade module.
 */
public enum TradeMessage implements MessageKey
{
    /** The title of the menu of the skins on sale. */
    SKINS_SALE_TITLE("skins.sale.title"),
    /** The button that shows the skins on sale. */
    SKINS_SALE_OPEN("skins.sale.open"),
    /** How many skins are on sale. */
    SKINS_SALE_COUNT("skins.sale.count"),
    /** This skin is on sale. */
    SKINS_SALE_YES("skins.sale.chosen"),
    /** This skin is not on sale. */
    SKINS_SALE_NO("skins.sale.left-out"),
    /** A click stops the sale of this skin. */
    SKINS_SALE_REMOVE("skins.sale.remove"),
    /** A click puts this skin on sale. */
    SKINS_SALE_ADD("skins.sale.add"),
    /** The title of the menu of the next rotation. */
    SKINS_NEXT_TITLE("skins.next.title"),
    /** The button that shows the next rotation. */
    SKINS_NEXT_OPEN("skins.next.open"),
    /** How many skins are in the next rotation. */
    SKINS_NEXT_COUNT("skins.next.count"),
    /** This skin is in the next rotation. */
    SKINS_NEXT_YES("skins.next.chosen"),
    /** This skin is not in the next rotation. */
    SKINS_NEXT_NO("skins.next.left-out"),
    /** A click takes this skin out of the next rotation. */
    SKINS_NEXT_REMOVE("skins.next.remove"),
    /** A click adds this skin to the next rotation. */
    SKINS_NEXT_ADD("skins.next.add"),
    /** The next rotation needs at least one skin. */
    SKINS_NEXT_EMPTY("skins.next.empty"),
    /** When the next rotation starts. */
    SKINS_DATE("skins.date.value"),
    /** The next rotation has no date. */
    SKINS_DATE_NONE("skins.date.none"),
    /** A click chooses a first date. */
    SKINS_DATE_CHOOSE("skins.date.choose"),
    /** The clicks that move the date by one day. */
    SKINS_DATE_DAY("skins.date.day"),
    /** The clicks that move the date by one hour. */
    SKINS_DATE_HOUR("skins.date.hour"),
    /** The button that forgets the date. */
    SKINS_DATE_CANCEL("skins.date.cancel"),
    /** The selection stays without its date. */
    SKINS_DATE_CANCEL_ABOUT("skins.date.cancel-about"),
    /** The date must be in the future. */
    SKINS_DATE_PAST("skins.date.past"),
    /** The price of a skin. */
    SKINS_PRICE("skins.price"),
    /** The shop has no skin. */
    SKINS_NONE("skins.none"),
    /** The button to the previous page. */
    SKINS_PREVIOUS("skins.previous"),
    /** The button to the next page. */
    SKINS_FOLLOWING("skins.following"),
    /** The database does not answer. */
    SKINS_UNAVAILABLE("skins.unavailable");

    private final String m_path;

    TradeMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
