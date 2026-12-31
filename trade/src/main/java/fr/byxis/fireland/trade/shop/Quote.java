package fr.byxis.fireland.trade.shop;

import java.math.BigDecimal;

/**
 * The prices of an item for one player.
 *
 * @param buy  what the player pays for one purchase
 * @param sell what the player gets for one item sold back
 */
public record Quote(BigDecimal buy, BigDecimal sell)
{
}
