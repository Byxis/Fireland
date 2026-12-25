package fr.byxis.fireland.hub.moderation.sheet;

import java.util.UUID;
import org.bukkit.inventory.ItemStack;

/**
 * A slot that changes at the next connection of a player.
 *
 * @param player the player
 * @param slot   the slot of their inventory
 * @param before the item that must be there, or an empty one
 * @param after  the item that replaces it, or an empty one
 */
record AwayChange(UUID player, int slot, ItemStack before, ItemStack after)
{
}
