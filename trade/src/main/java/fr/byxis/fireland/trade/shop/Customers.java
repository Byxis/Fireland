package fr.byxis.fireland.trade.shop;

import org.bukkit.entity.Player;

/**
 * What the shops need to know about a player, given by the module that owns the levels and the nations. The trade module
 * does not depend on it.
 */
public interface Customers
{
    /**
     * Tell if a player has the level to use a shop.
     *
     * @param _player the player
     * @param _shop   the name of the shop
     * @return whether the shop is open to the player
     */
    boolean canUse(Player _player, String _shop);

    /**
     * Get the share of the normal price that a player pays in a shop of a nation.
     *
     * @param _player the player
     * @param _side   the nation of the shop
     * @return the percentage, 100 when nothing changes
     */
    int pricePercent(Player _player, Side _side);
}
