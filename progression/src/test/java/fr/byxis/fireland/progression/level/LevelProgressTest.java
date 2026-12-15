package fr.byxis.fireland.progression.level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;

class LevelProgressTest
{
    private static final ExperienceCurve CURVE = new ExperienceCurve(4, Map.of(
            0, new ExperienceCurve.Slope(10, 10),
            2, new ExperienceCurve.Slope(100, 5)));

    @Test
    void keepsThePointsThatDoNotReachTheNextLevel()
    {
        assertEquals(new LevelProgress(0, 9), LevelProgress.START.add(9, CURVE));
    }

    @Test
    void reachesALevelWithExactlyItsPoints()
    {
        assertEquals(new LevelProgress(1, 0), LevelProgress.START.add(10, CURVE));
    }

    @Test
    void reachesSeveralLevelsAtOnceAcrossAChangeOfSlope()
    {
        assertEquals(new LevelProgress(3, 7), LevelProgress.START.add(10 + 20 + 100 + 7, CURVE));
    }

    @Test
    void losesThePointsAboveTheLastLevel()
    {
        LevelProgress last = LevelProgress.START.add(100_000, CURVE);

        assertEquals(new LevelProgress(4, 0), last);
        assertEquals(last, last.add(50, CURVE));
    }

    @Test
    void refusesToRemovePoints()
    {
        assertThrows(IllegalArgumentException.class, () -> LevelProgress.START.add(-1, CURVE));
    }

    @Test
    void refusesALevelOutsideTheCurve()
    {
        assertThrows(IllegalArgumentException.class, () -> LevelProgress.at(5, CURVE));
        assertThrows(IllegalArgumentException.class, () -> LevelProgress.at(-1, CURVE));
        assertEquals(new LevelProgress(4, 0), LevelProgress.at(4, CURVE));
    }
}
