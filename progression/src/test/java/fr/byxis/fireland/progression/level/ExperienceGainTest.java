package fr.byxis.fireland.progression.level;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.progression.nation.Nation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ExperienceGainTest
{
    private static final NationShare SHARE = new NationShare(150, 50);

    @ParameterizedTest
    @CsvSource({"STATE, 4", "OUTCASTS, 1", "NEUTRAL, 3"})
    void theFavoredNationReceivesMoreAndANeutralPlayerTheNormalAmount(Nation _nation, int _points)
    {
        assertEquals(_points, new ExperienceGain(3, Nation.STATE).pointsFor(_nation, SHARE, 0));
    }

    @ParameterizedTest
    @CsvSource({"STATE", "OUTCASTS", "NEUTRAL"})
    void everybodyReceivesTheSameWithoutAFavoredNation(Nation _nation)
    {
        assertEquals(50, new ExperienceGain(50, null).pointsFor(_nation, SHARE, 0));
    }

    @Test
    void aBoosterIsRoundedInFavorOfThePlayer()
    {
        assertEquals(5, new ExperienceGain(3, Nation.STATE).pointsFor(Nation.STATE, SHARE, 25));
        assertEquals(350, new ExperienceGain(200, null).pointsFor(Nation.NEUTRAL, SHARE, 75));
    }
}
