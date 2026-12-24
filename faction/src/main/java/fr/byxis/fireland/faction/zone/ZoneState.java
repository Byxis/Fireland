package fr.byxis.fireland.faction.zone;

import fr.byxis.fireland.faction.Faction;
import java.util.Optional;

/**
 * What the players can see of a zone, at one moment.
 *
 * @param zone     the zone
 * @param owner    the faction that owns it, or empty
 * @param holder   the faction that has the points, or empty
 * @param before   the points one second before, from 0 to 100
 * @param percent  the points now, from 0 to 100
 * @param isActive whether a capture is possible or goes on
 * @param presence the players around the zone
 */
record ZoneState(Zone zone, Optional<Faction> owner, Optional<Faction> holder, int before, int percent, boolean isActive,
        ZonePresence presence)
{
}
