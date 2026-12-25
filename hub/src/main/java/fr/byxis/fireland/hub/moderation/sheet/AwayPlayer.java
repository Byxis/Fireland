package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.common.place.Place;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.bukkit.inventory.ItemStack;

/**
 * What the server saved about a player when they left.
 *
 * @param items      the inventory by slot, with the armor and the left hand. An empty slot has an empty item
 * @param unreadable the slots whose item cannot be read
 * @param held       the items that were on the cursor or in a workstation. They go in the inventory at the next connection
 * @param health     the health, from 0 to 20
 * @param place      where the player left
 * @param departure  when the file was written
 * @param isBuilding whether they were in the build mode. The items are then the ones of the creative mode
 */
public record AwayPlayer(List<ItemStack> items, Set<Integer> unreadable, List<ItemStack> held, double health, Place place,
                         Instant departure, boolean isBuilding)
{
}
