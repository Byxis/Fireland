package fr.byxis.fireland.faction.zone;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * When the zones can be captured, each day, in the time of Paris.
 *
 * @param opens  the first hour
 * @param closes the hour when no capture can start any more
 */
record CaptureSchedule(int opens, int closes)
{
    /** The time zone of the players. */
    static final ZoneId TIME_ZONE = ZoneId.of("Europe/Paris");

    /**
     * Tell whether a capture can start.
     *
     * @param _now the date
     * @return true between the two hours
     */
    boolean isOpen(Instant _now)
    {
        int hour = _now.atZone(TIME_ZONE).getHour();
        return hour >= opens && hour < closes;
    }

    /**
     * Get the day of a date.
     *
     * @param _date the date
     * @return the day in Paris
     */
    static LocalDate dayOf(Instant _date)
    {
        return LocalDate.ofInstant(_date, TIME_ZONE);
    }
}
