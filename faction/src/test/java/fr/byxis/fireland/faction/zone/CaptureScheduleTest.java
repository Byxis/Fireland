package fr.byxis.fireland.faction.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CaptureScheduleTest
{
    private final CaptureSchedule m_schedule = new CaptureSchedule(18, 20);

    @ParameterizedTest
    @CsvSource({
            "2026-12-23T16:59:59Z, false",
            "2026-12-23T17:00:00Z, true",
            "2026-12-23T18:59:59Z, true",
            "2026-12-23T19:00:00Z, false",
            "2026-07-23T16:00:00Z, true",
            "2026-07-23T18:00:00Z, false"
    })
    void theHoursAreTheOnesOfParis(Instant _now, boolean _isOpen)
    {
        assertEquals(_isOpen, m_schedule.isOpen(_now));
    }
}
