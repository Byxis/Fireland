package fr.byxis.fireland.faction.bunker;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What the database holds.
 *
 * @param bunkers the bunkers
 * @param chests  the stored items of the chests that are not empty, by slot
 * @param returns where the players who are in a bunker go back
 */
record StoredBunkers(List<Bunker> bunkers, Map<ChestId, Map<Integer, byte[]>> chests, Map<UUID, ReturnPlace> returns)
{
}
