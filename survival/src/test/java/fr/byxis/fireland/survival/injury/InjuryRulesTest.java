package fr.byxis.fireland.survival.injury;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class InjuryRulesTest
{
    private static final InjurySettings SETTINGS = new InjurySettings(1.25, 0.5, 0.1);

    private static boolean isLegBroken(double _damage, double _dice)
    {
        return new InjuryRules(SETTINGS, () -> _dice).isLegBroken(_damage);
    }

    @Test
    void aFallHurtsAQuarterMore()
    {
        assertEquals(10, new InjuryRules(SETTINGS, () -> 0).damageOf(8, false));
    }

    @Test
    void aSoftLandingHalvesTheDamage()
    {
        assertEquals(5, new InjuryRules(SETTINGS, () -> 0).damageOf(8, true));
    }

    @Test
    void eachPointOfDamageGivesTenPercentOfChances()
    {
        assertTrue(isLegBroken(4, 0.39));
        assertFalse(isLegBroken(4, 0.4));
    }

    @Test
    void tenPointsAlwaysBreakTheLeg()
    {
        assertTrue(isLegBroken(10, 0.999));
    }

    @Test
    void aFallWithoutDamageNeverBreaksTheLeg()
    {
        assertFalse(isLegBroken(0, 0));
    }

    @Test
    void readsTheShippedFile()
    {
        assertEquals(SETTINGS, InjuryFixture.SETTINGS);
    }
}
