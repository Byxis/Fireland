package fr.byxis.fireland.faction.zone;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;

/**
 * The players around a zone, at one moment.
 *
 * @param near       every player who sees what happens to the zone
 * @param beginners  the players in the circle whose level is too low, although their faction can capture
 * @param inside     the players who capture, by the number of their faction, without the absent factions
 * @param supporting the players who help, in the circle or around it, by the number of their faction
 */
record ZonePresence(Set<Player> near, Set<Player> beginners, Map<Integer, Set<UUID>> inside,
        Map<Integer, Set<UUID>> supporting)
{
}
