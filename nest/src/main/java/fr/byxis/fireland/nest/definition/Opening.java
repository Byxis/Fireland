package fr.byxis.fireland.nest.definition;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * When the players can enter a nest.
 *
 * @param days     the days it is open, in Paris time. Every day if there is none
 * @param cooldown how long a player waits after a success, or null for the time common to all the nests
 */
public record Opening(Set<DayOfWeek> days, @Nullable Duration cooldown)
{
    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    /**
     * Copy the days.
     */
    public Opening
    {
        days = Set.copyOf(days);
    }

    /**
     * Tell if a group can enter.
     *
     * @param _now the current date
     * @return whether the day is one of the opened ones
     */
    public boolean isOpenAt(Instant _now)
    {
        return days.isEmpty() || days.contains(_now.atZone(PARIS).getDayOfWeek());
    }
}
