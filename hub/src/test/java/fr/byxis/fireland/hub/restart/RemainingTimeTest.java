package fr.byxis.fireland.hub.restart;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class RemainingTimeTest
{
    @Test
    void hidesTheUnitsThatAreZero()
    {
        assertEquals("15 s", RemainingTime.format(Duration.ofSeconds(15)));
        assertEquals("10 min", RemainingTime.format(Duration.ofMinutes(10)));
        assertEquals("24 h", RemainingTime.format(Duration.ofDays(1)));
        assertEquals("1 h 1 min 1 s", RemainingTime.format(Duration.ofSeconds(3661)));
        assertEquals("0 s", RemainingTime.format(Duration.ZERO));
    }

    @Test
    void countsAStartedSecondAsAWholeOne()
    {
        assertEquals("1 min", RemainingTime.format(Duration.ofMillis(59_001)));
    }
}
