package fr.byxis.fireland.faction;

import java.time.Instant;
import java.util.UUID;

/**
 * A player who is no longer in a faction.
 *
 * @param player   the player
 * @param faction  the number of the faction
 * @param name     the name that the faction had
 * @param date     when it happened
 * @param isUnread whether the player still has to be told
 */
public record Departure(UUID player, int faction, String name, Instant date, boolean isUnread)
{
    /**
     * Remember that the player was told.
     *
     * @return the changed departure
     */
    Departure asRead()
    {
        return new Departure(player, faction, name, date, false);
    }
}
