package fr.byxis.fireland.faction.zone;

import java.util.Map;

/**
 * Who holds the zones and for how long, at one moment. This is what the database stores.
 *
 * @param owners  the owner of each zone that is not free, by the name of the zone
 * @param seconds how long each faction held each zone, without the current owners
 */
record HeldZones(Map<String, Ownership> owners, Map<Holding, Long> seconds)
{
    /**
     * Copy the maps, which can change.
     */
    HeldZones
    {
        owners = Map.copyOf(owners);
        seconds = Map.copyOf(seconds);
    }

    /**
     * A zone and a faction that held it.
     *
     * @param zone    the name of the zone
     * @param faction the number of the faction
     */
    record Holding(String zone, int faction)
    {
    }
}
