package fr.byxis.fireland.hub.restart;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;

/**
 * The time before a planned restart.
 *
 * @param start when it was planned
 * @param end   when the server restarts
 */
public record Countdown(Instant start, Instant end)
{
    private static final Duration URGENT = Duration.ofSeconds(15);

    /**
     * Check the dates.
     */
    public Countdown
    {
        if (!end.isAfter(start))
        {
            throw new IllegalArgumentException("A countdown must end after its start");
        }
    }

    /**
     * Get the time left.
     *
     * @param _now the current time
     * @return the time before the restart, zero when it is over
     */
    public Duration remaining(Instant _now)
    {
        return _now.isBefore(end) ? Duration.between(_now, end) : Duration.ZERO;
    }

    /**
     * Get the part of the countdown that is left.
     *
     * @param _now the current time
     * @return a number from 1 at the start to 0 at the end
     */
    public float progress(Instant _now)
    {
        float progress = (float) remaining(_now).toMillis() / Duration.between(start, end).toMillis();
        return Math.min(progress, 1);
    }

    /**
     * Tell if the restart happens in 15 seconds or less.
     *
     * @param _now the current time
     * @return true at the very end
     */
    public boolean isUrgent(Instant _now)
    {
        return remaining(_now).compareTo(URGENT) <= 0;
    }

    /**
     * Tell if the server has to restart.
     *
     * @param _now the current time
     * @return true when no time is left
     */
    public boolean isOver(Instant _now)
    {
        return remaining(_now).isZero();
    }

    /**
     * Find what to announce since the last check. After a freeze of the server, only the last moment that passed counts.
     *
     * @param _lastCheck when this method was last asked, or the start of the countdown
     * @param _now       the current time
     * @param _moments   the moments to announce, as the time left before the restart
     * @return the moment that just passed, or nothing
     */
    public Optional<Duration> findAnnouncement(Instant _lastCheck, Instant _now, Collection<Duration> _moments)
    {
        Duration before = remaining(_lastCheck);
        Duration after = remaining(_now);
        return _moments.stream()
                .filter(moment -> moment.compareTo(before) < 0 && moment.compareTo(after) >= 0)
                .min(Comparator.naturalOrder());
    }
}
