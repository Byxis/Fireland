package fr.byxis.fireland.trade.workshop;

import org.bukkit.inventory.ItemStack;

/**
 * A weapon of the inventory of a player that can be repaired.
 *
 * @param slot  its slot in the inventory
 * @param item  a copy of the weapon as it was seen
 * @param wear  how worn it is, in percent, at least 1
 * @param price the scraps that its repair costs
 */
public record WornWeapon(int slot, ItemStack item, int wear, int price)
{
}
