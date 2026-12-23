package fr.byxis.fireland.faction;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/**
 * What changed since the last save.
 *
 * @param factions   the new state of each faction by its number, empty if it was disbanded
 * @param departures the players who left a faction, or who were told
 */
record FactionChanges(Map<Integer, Optional<Faction>> factions, Collection<Departure> departures)
{
    /**
     * Tell whether there is nothing to save.
     *
     * @return true if nothing changed
     */
    boolean isEmpty()
    {
        return factions.isEmpty() && departures.isEmpty();
    }
}
