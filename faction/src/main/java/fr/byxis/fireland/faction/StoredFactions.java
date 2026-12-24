package fr.byxis.fireland.faction;

import java.util.List;

/**
 * What the database holds when the server starts.
 *
 * @param factions   every faction
 * @param unread     the departures that the players do not know yet
 * @param lastNumber the highest number that a faction ever had, or 0
 */
record StoredFactions(List<Faction> factions, List<Departure> unread, int lastNumber)
{
}
