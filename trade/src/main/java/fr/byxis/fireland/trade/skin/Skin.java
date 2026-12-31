package fr.byxis.fireland.trade.skin;

import org.bukkit.Material;

/**
 * A skin that the shop can sell for tokens.
 *
 * @param permission the permission that the skin gives, which is also its identifier
 * @param name       the name in the menu, in MiniMessage
 * @param material   the item that shows it
 * @param model      the number of its model in the resource pack, or 0
 * @param price      the price in tokens
 * @param isOnSale   whether the players can buy it now
 * @param isNext     whether it is in the next rotation
 */
public record Skin(String permission, String name, Material material, int model, int price, boolean isOnSale, boolean isNext)
{
}
