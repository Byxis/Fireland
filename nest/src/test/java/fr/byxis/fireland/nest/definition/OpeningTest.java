package fr.byxis.fireland.nest.definition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class OpeningTest
{
    private static final Opening SUNDAY = new Opening(Set.of(DayOfWeek.SUNDAY), null);

    @ParameterizedTest
    @CsvSource({
        "2026-12-19T22:59:00Z, false",
        "2026-12-19T23:00:00Z, true",
        "2026-12-20T22:59:00Z, true",
        "2026-12-20T23:00:00Z, false"
    })
    void opensAndClosesAtMidnightInParis(Instant _now, boolean _isOpen)
    {
        assertEquals(_isOpen, SUNDAY.isOpenAt(_now));
    }

    @ParameterizedTest
    @CsvSource({
        "2027-03-27T22:59:00Z, false",
        "2027-03-27T23:00:00Z, true",
        "2027-03-28T21:59:00Z, true",
        "2027-03-28T22:00:00Z, false",
        "2027-10-30T21:59:00Z, false",
        "2027-10-30T22:00:00Z, true",
        "2027-10-31T22:59:00Z, true",
        "2027-10-31T23:00:00Z, false"
    })
    void followsTheChangeOfHour(Instant _now, boolean _isOpen)
    {
        assertEquals(_isOpen, SUNDAY.isOpenAt(_now));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-12-21T12:00:00Z", "2026-12-20T12:00:00Z"})
    void isOpenEveryDayByDefault(Instant _now)
    {
        assertTrue(new Opening(Set.of(), null).isOpenAt(_now));
    }
}
