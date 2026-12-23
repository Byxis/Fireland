package fr.byxis.fireland.link;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class NestAnswersTest
{
    private static final long DAY = 24000;

    private World m_world;

    @BeforeEach
    void setUp()
    {
        m_world = MockBukkit.mock().addSimpleWorld("world");
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @ParameterizedTest
    @CsvSource({"0, 12500, false", "0, 12501, true", "8, 18000, true", "8, 23000, false", "1, 18000, false",
            "7, 18000, false"})
    void theBloodMoonIsTheNightOfTheFullMoon(long _day, long _time, boolean _isUp)
    {
        m_world.setFullTime(_day * DAY + _time);

        assertEquals(_isUp, NestAnswers.isBloodMoon(m_world));
    }
}
