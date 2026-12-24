package fr.byxis.fireland.trade.skin;

import org.bukkit.Material;
import org.jetbrains.annotations.Nullable;

/**
 * A skin that the shop can sell for tokens.
 *
 * @param name     the unique name, which may hold old color codes
 * @param material the item that shows it, or null if the game does not know it any more
 * @param model    the number of its model in the resource pack, or 0
 * @param damage   the damage of the item that shows it
 * @param price    the price in tokens
 * @param isOnSale whether the players can buy it now
 * @param isNext   whether it is in the next rotation
 */
public record Skin(String name, @Nullable Material material, int model, int damage, int price, boolean isOnSale, boolean isNext)
{
}
