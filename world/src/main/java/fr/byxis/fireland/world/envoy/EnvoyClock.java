package fr.byxis.fireland.world.envoy;

import fr.byxis.fireland.common.time.PlayerTime;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Tells what happens between two moments. Nothing is caught up: only what falls between them is told.
 *
 * @param time          when the drop of the evening appears, in the time of Paris
 * @param announcements how long before that time the players are told
 */
record EnvoyClock(LocalTime time, List<Duration> announcements)
{
    Optional<EnvoyKind> dropBetween(Instant _previous, Instant _now)
    {
        ZonedDateTime drop = dropOf(today(_now));
        if (!isBetween(drop.toInstant(), _previous, _now))
        {
            return Optional.empty();
        }
        return Optional.of(drop.getDayOfWeek() == DayOfWeek.SATURDAY ? EnvoyKind.SATURDAY : EnvoyKind.DAILY);
    }

    Optional<Duration> announcementBetween(Instant _previous, Instant _now)
    {
        LocalDate today = today(_now);
        return announcements.stream()
                .filter(before -> isBetween(dropOf(today).toInstant().minus(before), _previous, _now)
                        || isBetween(dropOf(today.plusDays(1)).toInstant().minus(before), _previous, _now))
                .findFirst();
    }

    private ZonedDateTime dropOf(LocalDate _day)
    {
        return ZonedDateTime.of(_day, time, PlayerTime.ZONE);
    }

    private static LocalDate today(Instant _now)
    {
        return LocalDate.ofInstant(_now, PlayerTime.ZONE);
    }

    private static boolean isBetween(Instant _moment, Instant _previous, Instant _now)
    {
        return _moment.isAfter(_previous) && !_moment.isAfter(_now);
    }
}
