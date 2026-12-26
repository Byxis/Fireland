package fr.byxis.fireland.faction.bunker;

import fr.byxis.fireland.common.place.Place;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * What must be written together. An empty value is removed from the database.
 *
 * @param bunkers the bunkers, by faction
 * @param chests  the items of the chests, by slot
 * @param returns where the players who are in a bunker go back
 */
record BunkerChanges(Map<Integer, Optional<Bunker>> bunkers, Map<ChestId, Optional<Map<Integer, byte[]>>> chests,
        Map<UUID, Optional<Place>> returns)
{
    /**
     * Tell whether nothing changed.
     *
     * @return true if there is nothing to write
     */
    boolean isEmpty()
    {
        return bunkers.isEmpty() && chests.isEmpty() && returns.isEmpty();
    }
}
