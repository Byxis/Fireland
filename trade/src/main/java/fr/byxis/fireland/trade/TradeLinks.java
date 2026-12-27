package fr.byxis.fireland.trade;

import fr.byxis.fireland.trade.shop.Customers;
import java.util.function.BiConsumer;
import org.bukkit.entity.Player;

/**
 * What this module needs from the ones that it does not know. The plugin makes the links.
 *
 * @param customers the levels and the nations of the players
 * @param give      gives a permission to a connected player for good, such as a familiar bought with money
 */
public record TradeLinks(Customers customers, BiConsumer<Player, String> give)
{
}
