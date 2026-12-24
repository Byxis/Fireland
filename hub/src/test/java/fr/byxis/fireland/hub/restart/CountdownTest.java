package fr.byxis.fireland.hub.restart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class CountdownTest
{
    private static final Instant START = Instant.parse("2027-01-01T12:00:00Z");
    private static final Duration LONG = Duration.ofMinutes(10);
    private static final Duration SHORT = Duration.ofMinutes(1);
    private static final Duration LAST = Duration.ofSeconds(15);
    private static final List<Duration> MOMENTS = List.of(LONG, SHORT, LAST);

    private static Countdown lasting(Duration _duration)
    {
        return new Countdown(START, START.plus(_duration));
    }

    private static Instant after(long _seconds)
    {
        return START.plusSeconds(_seconds);
    }

    private static List<Duration> announcements(Countdown _countdown)
    {
        long seconds = Duration.between(_countdown.start(), _countdown.end()).toSeconds();
        return LongStream.rangeClosed(1, seconds)
                .mapToObj(second -> _countdown.findAnnouncement(after(second - 1), after(second), MOMENTS))
                .flatMap(Optional::stream)
                .toList();
    }

    @Test
    void announcesEachMomentOnce()
    {
        assertEquals(MOMENTS, announcements(lasting(Duration.ofMinutes(11))));
    }

    @Test
    void skipsTheMomentsThatAreNotShorterThanTheCountdown()
    {
        assertEquals(List.of(SHORT, LAST), announcements(lasting(LONG)));
        assertEquals(List.of(LAST), announcements(lasting(SHORT)));
    }

    @Test
    void announcesOnlyTheLastMomentAfterAFreeze()
    {
        assertEquals(Optional.of(LAST), lasting(Duration.ofMinutes(11)).findAnnouncement(START, after(650), MOMENTS));
    }

    @Test
    void countsUntilZero()
    {
        Countdown countdown = lasting(SHORT);

        assertEquals(1, countdown.progress(START));
        assertEquals(0.5f, countdown.progress(after(30)));
        assertEquals(0, countdown.progress(after(90)));
        assertEquals(Duration.ZERO, countdown.remaining(after(90)));
        assertFalse(countdown.isOver(after(59)));
        assertTrue(countdown.isOver(after(60)));
    }

    @Test
    void keepsAFullBarWhenTheClockGoesBack()
    {
        assertEquals(1, lasting(SHORT).progress(START.minusSeconds(30)));
    }

    @Test
    void isUrgentForTheLastFifteenSeconds()
    {
        assertFalse(lasting(SHORT).isUrgent(after(44)));
        assertTrue(lasting(SHORT).isUrgent(after(45)));
    }

    @Test
    void refusesACountdownWithoutTime()
    {
        assertThrows(IllegalArgumentException.class, () -> new Countdown(START, START));
    }
}
