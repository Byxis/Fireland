package fr.byxis.fireland.nest.entry;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.jetbrains.annotations.Nullable;

/**
 * What the rules need to know about a player who wants to enter a nest, at one moment.
 *
 * @param faction       every member of their faction, themselves included, or nobody without faction
 * @param hasPermission whether they have the permission of this nest
 * @param isFighting    whether they are in combat
 * @param isInNest      whether they are already in a group
 * @param level         their level
 * @param hasItem       tells whether an item, by its identifier or its material, is in their inventory
 * @param lastSuccess   when they last succeeded in this nest, or null
 */
public record Visitor(Set<UUID> faction, boolean hasPermission, boolean isFighting, boolean isInNest, int level,
                      Predicate<String> hasItem, @Nullable Instant lastSuccess)
{
}
