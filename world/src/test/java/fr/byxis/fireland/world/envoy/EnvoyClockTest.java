package fr.byxis.fireland.world.envoy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EnvoyClockTest
{
    private static final EnvoyClock CLOCK = new EnvoyClock(LocalTime.of(20, 0),
            List.of(Duration.ofMinutes(5), Duration.ofSeconds(10)));

    @ParameterizedTest
    @CsvSource({
        "2027-01-01T18:59:59Z, 2027-01-01T19:00:00Z, DAILY",
        "2027-01-02T18:59:59Z, 2027-01-02T19:00:00Z, SATURDAY",
        "2027-07-05T17:59:59Z, 2027-07-05T18:00:00Z, DAILY",
    })
    void dropsAtEightInParis(Instant _previous, Instant _now, EnvoyKind _kind)
    {
        assertEquals(Optional.of(_kind), CLOCK.dropBetween(_previous, _now));
    }

    @ParameterizedTest
    @CsvSource({
        "2027-01-01T19:00:00Z, 2027-01-01T19:00:01Z",
        "2027-01-01T19:05:00Z, 2027-01-01T19:05:01Z",
        "2027-01-01T18:59:58Z, 2027-01-01T18:59:59Z",
    })
    void dropsNothingBeforeOrAfter(Instant _previous, Instant _now)
    {
        assertEquals(Optional.empty(), CLOCK.dropBetween(_previous, _now));
    }

    @ParameterizedTest
    @CsvSource({
        "2027-01-01T18:54:59Z, 2027-01-01T18:55:00Z, PT5M",
        "2027-01-01T18:59:49Z, 2027-01-01T18:59:50Z, PT10S",
    })
    void tellsThePlayersBefore(Instant _previous, Instant _now, Duration _before)
    {
        assertEquals(Optional.of(_before), CLOCK.announcementBetween(_previous, _now));
    }
}
