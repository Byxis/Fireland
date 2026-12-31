package fr.byxis.fireland.survival.infection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.survival.SurvivalServer;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class InfectionRulesTest
{
    private static final Instant NOW = Instant.parse("2027-01-01T12:00:00Z");
    private static final InfectionSettings SETTINGS = InfectionSettings.from(SurvivalServer.shippedFile("infections.yml"));

    private double m_dice;
    private final InfectionRules m_rules = new InfectionRules(SETTINGS, () -> m_dice);

    private InfectionStatus infected(InfectionKind _kind)
    {
        return m_rules.infect(InfectionStatus.HEALTHY, _kind, NOW);
    }

    private static Instant after(long _seconds)
    {
        return NOW.plusSeconds(_seconds);
    }

    @ParameterizedTest
    @CsvSource({"0.329, 0, true", "0.33, 0, false", "0.065, 0.8, true", "0.067, 0.8, false"})
    void theArmorReducesTheChance(double _dice, double _protection, boolean _isCaught)
    {
        m_dice = _dice;

        assertEquals(_isCaught, m_rules.isCaught(_protection));
    }

    @ParameterizedTest
    @CsvSource({"PRIMARY, 5", "BUBONIC, 5", "KERATINIC, 4", "NECROPHAGIC, 3", "MYCELIAL, 4", "BRUTAL, 2"})
    void killsAtTheEndOfItsDuration(InfectionKind _kind, long _minutes)
    {
        Infection infection = infected(_kind).infection().orElseThrow();

        assertFalse(m_rules.isOver(infection, after(_minutes * 60 - 1)));
        assertTrue(m_rules.isOver(infection, after(_minutes * 60)));
    }

    @Test
    void cannotCatchTwoInfections()
    {
        assertTrue(m_rules.isVulnerable(InfectionStatus.HEALTHY, NOW));
        assertFalse(m_rules.isVulnerable(infected(InfectionKind.PRIMARY), NOW));
    }

    @Test
    void aVaccineProtectsAHealthyPlayerForTenMinutes()
    {
        InfectionStatus immune = m_rules.vaccinate(InfectionStatus.HEALTHY, NOW).orElseThrow();

        assertFalse(m_rules.isVulnerable(immune, after(599)));
        assertTrue(m_rules.isVulnerable(immune, after(600)));
        assertEquals(Optional.empty(), m_rules.vaccinate(immune, after(599)));
    }

    @ParameterizedTest
    @CsvSource({"PRIMARY, BUBONIC", "BUBONIC, KERATINIC", "KERATINIC, NECROPHAGIC", "NECROPHAGIC, MYCELIAL",
        "MYCELIAL, BRUTAL"})
    void aVaccineMakesAnInfectionWorseAndStartsItAgain(InfectionKind _before, InfectionKind _after)
    {
        InfectionStatus worse = m_rules.vaccinate(infected(_before), after(60)).orElseThrow();

        assertEquals(new Infection(_after, after(60).plus(SETTINGS.of(_after).duration()), false), worse.current());
    }

    @Test
    void aVaccineDoesNothingToTheLastInfection()
    {
        assertEquals(Optional.empty(), m_rules.vaccinate(infected(InfectionKind.BRUTAL), NOW));
    }

    @Test
    void aSerumWorksOnceInFour()
    {
        m_dice = 0.249;
        assertTrue(m_rules.isSerumWorking());
        m_dice = 0.25;
        assertFalse(m_rules.isSerumWorking());
    }

    @Test
    void aMinuteRemainsForWhoComesBackTooLate()
    {
        InfectionStatus back = m_rules.comeBack(infected(InfectionKind.PRIMARY), after(3600));

        assertEquals(new Infection(InfectionKind.PRIMARY, after(3660), true), back.current());
        assertEquals(Duration.ofMinutes(4), m_rules.elapsed(back.current(), after(3600)));
    }

    @Test
    void theMinuteIsGivenOnceForEachInfection()
    {
        InfectionStatus back = m_rules.comeBack(infected(InfectionKind.PRIMARY), after(3600));

        assertEquals(back, m_rules.comeBack(back, after(7200)));
        assertFalse(m_rules.infect(back, InfectionKind.BRUTAL, after(3600)).current().isMinuteGiven());
    }

    @Test
    void nothingIsGivenToWhoComesBackInTime()
    {
        InfectionStatus infected = infected(InfectionKind.PRIMARY);

        assertEquals(infected, m_rules.comeBack(infected, after(240)));
        assertEquals(InfectionStatus.HEALTHY, m_rules.comeBack(InfectionStatus.HEALTHY, after(240)));
    }

    @Test
    void aPlayerCoughsMoreAndMore()
    {
        m_dice = 0.15;
        assertFalse(m_rules.isCoughing(0));
        m_dice = 0.99;
        assertTrue(m_rules.isCoughing(1));
        assertEquals(0.5, m_rules.progress(infected(InfectionKind.KERATINIC).current(), after(120)));
    }

    @Test
    void theEffectsGrowWithTheMinutes()
    {
        KindSettings bubonic = SETTINGS.of(InfectionKind.BUBONIC);

        assertEquals(Map.of("weakness", 1), bubonic.effectsAt(1));
        assertEquals(Map.of("weakness", 2, "poison", 1), bubonic.effectsAt(3));
        assertEquals(Map.of(), SETTINGS.of(InfectionKind.PRIMARY).effectsAt(4));
    }

    @ParameterizedTest
    @CsvSource({"Infecte, PRIMARY", "Hurleur, BUBONIC", "Malabar, KERATINIC", "Vautour, NECROPHAGIC", "Rejeton, MYCELIAL",
        "Chimere, MYCELIAL"})
    void eachCreatureGivesItsInfection(String _creature, InfectionKind _kind)
    {
        assertEquals(Optional.of(_kind), SETTINGS.givenBy(_creature));
        assertEquals(Optional.empty(), SETTINGS.givenBy("Charybde"));
    }
}
