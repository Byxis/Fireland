package fr.byxis.fireland.hub.profile;

import fr.byxis.fireland.progression.nation.Nation;
import fr.byxis.fireland.progression.nation.RankName;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * What a player can read about a survivor.
 *
 * @param player      the survivor
 * @param name        their name
 * @param isOnline    true if the reader can see them on the server
 * @param level       their level
 * @param nation      their nation
 * @param rank        their rank in the nation
 * @param grade       their paid rank, known while they are connected
 * @param firstJoined when they came for the first time, if the server knows it
 * @param faction     the name of their faction
 * @param bounty      the money offered for them, or 0
 * @param bountyEnd   when the bounty ends
 */
public record Profile(UUID player, String name, boolean isOnline, int level, Nation nation, RankName rank,
                      Optional<String> grade, Optional<Instant> firstJoined, Optional<String> faction, long bounty,
                      Optional<Instant> bountyEnd)
{
}
