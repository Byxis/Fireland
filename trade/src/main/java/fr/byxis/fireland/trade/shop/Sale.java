package fr.byxis.fireland.trade.shop;

import java.math.BigDecimal;

/**
 * What a player sold back.
 *
 * @param count how many items were taken, zero if none
 * @param paid  the money given for them
 */
public record Sale(int count, BigDecimal paid)
{
    /** Nothing was sold. */
    public static final Sale NONE = new Sale(0, BigDecimal.ZERO);
}
