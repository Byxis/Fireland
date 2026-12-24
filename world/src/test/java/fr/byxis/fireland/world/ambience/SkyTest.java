package fr.byxis.fireland.world.ambience;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SkyTest
{
    private static final long DAY = 24_000;

    @ParameterizedTest
    @CsvSource({"0, DAY", "12499, DAY", "12500, BLOOD_MOON", "22999, BLOOD_MOON", "23000, DAY", "23999, DAY"})
    void theNightHasLimits(long _time, Sky _expected)
    {
        assertEquals(_expected, Sky.at(_time));
        assertEquals(_expected, Sky.at(8 * DAY + _time));
    }

    @Test
    void oneNightOutOfEightIsABloodMoon()
    {
        for (int day = 0; day < 16; day++)
        {
            assertEquals(day % 8 == 0 ? Sky.BLOOD_MOON : Sky.NIGHT, Sky.at(day * DAY + 18_000), "day " + day);
        }
    }
}
