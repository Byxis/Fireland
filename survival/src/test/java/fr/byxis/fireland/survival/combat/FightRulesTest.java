package fr.byxis.fireland.survival.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class FightRulesTest
{
    private static final int MINIMUM = 10;

    private final FightRules m_rules = new FightRules(MINIMUM);

    @Test
    void allowsTwoPlayersOfTheMinimumLevel()
    {
        assertEquals(Optional.empty(), m_rules.refusalOf(new Fight(false, false, MINIMUM, MINIMUM)));
    }

    @Test
    void refusesAVictimBelowTheMinimumLevel()
    {
        assertEquals(Optional.of(FightRefusal.VICTIM_LEVEL),
                m_rules.refusalOf(new Fight(false, false, MINIMUM, MINIMUM - 1)));
    }

    @Test
    void refusesAnAttackerBelowTheMinimumLevel()
    {
        assertEquals(Optional.of(FightRefusal.ATTACKER_LEVEL),
                m_rules.refusalOf(new Fight(false, false, MINIMUM - 1, MINIMUM)));
    }

    @Test
    void refusesAllies()
    {
        assertEquals(Optional.of(FightRefusal.ALLIES), m_rules.refusalOf(new Fight(false, true, MINIMUM, MINIMUM)));
    }

    @Test
    void namesTheProtectionBeforeEverythingElse()
    {
        assertEquals(Optional.of(FightRefusal.PROTECTED), m_rules.refusalOf(new Fight(true, true, 1, 1)));
    }

    @Test
    void namesTheAllianceBeforeTheLevel()
    {
        assertEquals(Optional.of(FightRefusal.ALLIES), m_rules.refusalOf(new Fight(false, true, 1, 1)));
    }
}
