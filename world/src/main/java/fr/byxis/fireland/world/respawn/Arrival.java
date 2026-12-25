package fr.byxis.fireland.world.respawn;

import fr.byxis.fireland.common.place.Place;

/**
 * Where a player comes back to life in a safe zone.
 *
 * @param owner the nation of the zone, neutral for a zone open to everybody
 * @param place the place, inside the zone
 */
public record Arrival(Side owner, Place place)
{
}
