package fr.byxis.fireland.trade.skin;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RotationDateTest
{
    private static final Instant NOW = Instant.parse("2027-03-26T20:30:00Z");

    private final RotationDate m_dates = new RotationDate(InstantSource.fixed(NOW), ZoneId.of("Europe/Paris"));

    @Test
    void startsTomorrowEveningAtFirst()
    {
        assertEquals(Instant.parse("2027-03-27T17:00:00Z"), m_dates.first());
    }

    @Test
    void keepsTheHourWhenTheClocksChange()
    {
        assertEquals(Optional.of(Instant.parse("2027-03-28T16:00:00Z")),
                m_dates.move(m_dates.first(), 1, ChronoUnit.DAYS));
    }

    @Test
    void movesByOneHour()
    {
        assertEquals(Optional.of(Instant.parse("2027-03-27T16:00:00Z")),
                m_dates.move(m_dates.first(), -1, ChronoUnit.HOURS));
    }

    @Test
    void refusesADateThatIsNotInTheFuture()
    {
        assertEquals(Optional.empty(), m_dates.move(m_dates.first(), -1, ChronoUnit.DAYS));
        assertEquals(Optional.empty(), m_dates.move(NOW.plus(1, ChronoUnit.HOURS), -1, ChronoUnit.HOURS));
    }
}
