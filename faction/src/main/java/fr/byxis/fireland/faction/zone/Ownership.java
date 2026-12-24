package fr.byxis.fireland.faction.zone;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/**
 * A zone that belongs to a faction.
 *
 * @param faction      the number of the faction
 * @param since        when it was captured
 * @param paidOn       the last day whose gain was paid, which is first the day of the capture
 * @param participants the players who took part in the capture
 */
public record Ownership(int faction, Instant since, LocalDate paidOn, Set<UUID> participants)
{
    /**
     * Create an ownership.
     */
    public Ownership
    {
        participants = Set.copyOf(participants);
    }

    /**
     * Remember that the gains were paid.
     *
     * @param _day the last day that was paid
     * @return the changed ownership
     */
    Ownership withPaidOn(LocalDate _day)
    {
        return new Ownership(faction, since, _day, participants);
    }

    /**
     * Get when another faction can attack the zone.
     *
     * @param _zone the zone
     * @return the end of the protection
     */
    Instant contestableAt(Zone _zone)
    {
        return since.plus(_zone.protection());
    }

    /**
     * Get when the zone becomes free.
     *
     * @param _zone the zone
     * @return the end of the ownership
     */
    Instant endsAt(Zone _zone)
    {
        return since.plus(_zone.duration());
    }
}
