package fr.byxis.fireland.survival.stealth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

class StealthRulesTest
{
    private static final Set<EquipmentSlot> NONE = Set.of();
    private static final Set<EquipmentSlot> FULL_SET = Set.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET);
    private static final Posture WALKING = new Posture(true, false, false, false, false, false, NONE, false);
    private static final Posture SNEAKING = new Posture(true, true, false, false, false, false, NONE, false);
    private static final Posture SPRINTING = new Posture(true, false, true, false, false, false, NONE, false);

    private final StealthRules m_rules = new StealthRules(StealthFixture.SETTINGS);

    private static Posture sprintingIn(Set<EquipmentSlot> _camouflage)
    {
        return new Posture(true, false, true, false, false, false, _camouflage, false);
    }

    private boolean isNoticed(Posture _posture, double _distance)
    {
        return m_rules.isNoticed(new Stealth(m_rules.score(_posture), false, false, false), _distance);
    }

    @Test
    void hidesPerfectlyAPlayerWhoDoesNothing()
    {
        assertEquals(100, m_rules.score(new Posture(false, false, false, false, false, false, NONE, false)));
    }

    @Test
    void eachSituationCostsItsOwnAmount()
    {
        assertEquals(70, m_rules.score(WALKING));
        assertEquals(90, m_rules.score(SNEAKING));
        assertEquals(50, m_rules.score(new Posture(false, false, true, false, false, false, NONE, false)));
        assertEquals(80, m_rules.score(new Posture(false, false, false, true, false, false, NONE, false)));
        assertEquals(85, m_rules.score(new Posture(false, false, false, false, true, false, NONE, false)));
        assertEquals(80, m_rules.score(new Posture(false, false, false, false, false, true, NONE, false)));
    }

    @Test
    void addsTheSituationsUp()
    {
        assertEquals(20, m_rules.score(SPRINTING));
        assertEquals(35, m_rules.score(new Posture(true, false, false, false, true, true, NONE, false)));
    }

    @Test
    void sneakingGivesNothingToAPlayerWhoStandsStill()
    {
        assertEquals(80, m_rules.score(new Posture(false, true, false, false, false, true, NONE, false)));
    }

    @Test
    void staysBetweenZeroAndTheMaximum()
    {
        assertEquals(0, m_rules.score(new Posture(true, false, true, true, true, true, NONE, false)));
        assertEquals(100, m_rules.score(new Posture(true, false, false, false, false, false, FULL_SET, false)));
    }

    @Test
    void aRevealingItemLeavesNothingWhateverThePlayerWears()
    {
        assertEquals(0, m_rules.score(new Posture(false, false, false, false, false, false, NONE, true)));
        assertEquals(0, m_rules.score(new Posture(false, false, false, false, false, false, FULL_SET, true)));
    }

    @Test
    void aFullCamouflageGivesEverything()
    {
        assertEquals(70, m_rules.score(sprintingIn(FULL_SET)));
    }

    @Test
    void eachPieceOfAnIncompleteCamouflageGivesHalf()
    {
        assertEquals(25, m_rules.score(sprintingIn(Set.of(EquipmentSlot.HEAD))));
        assertEquals(30, m_rules.score(sprintingIn(Set.of(EquipmentSlot.CHEST))));
        assertEquals(27.5, m_rules.score(sprintingIn(Set.of(EquipmentSlot.LEGS))));
        assertEquals(22.5, m_rules.score(sprintingIn(Set.of(EquipmentSlot.FEET))));
        assertEquals(42.5, m_rules.score(sprintingIn(Set.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS))));
    }

    @Test
    void noticesAPlayerFromTheDistancesOfTheGame()
    {
        assertTrue(isNoticed(SPRINTING, 51));
        assertFalse(isNoticed(SPRINTING, 51.3));
        assertTrue(isNoticed(WALKING, 7));
        assertFalse(isNoticed(WALKING, 7.3));
        assertTrue(isNoticed(SNEAKING, 0.7));
        assertFalse(isNoticed(SNEAKING, 0.9));
    }

    @Test
    void alwaysNoticesAPlayerWhoFired()
    {
        assertTrue(m_rules.isNoticed(new Stealth(100, true, true, false), 90));
    }

    @Test
    void seesAPlayerInFrontOfTheMonster()
    {
        assertTrue(m_rules.isSeen(16, 0, false));
        assertTrue(m_rules.isSeen(16, 60, false));
        assertFalse(m_rules.isSeen(16.1, 0, false));
        assertFalse(m_rules.isSeen(10, 60.1, false));
    }

    @Test
    void seesASneakingPlayerFromHalfAsFar()
    {
        assertTrue(m_rules.isSeen(8, 60, true));
        assertFalse(m_rules.isSeen(8.1, 0, true));
    }

    @Test
    void seesAPlayerNextToTheMonsterFromEverySide()
    {
        assertTrue(m_rules.isSeen(6, 180, false));
        assertFalse(m_rules.isSeen(6.1, 180, false));
        assertTrue(m_rules.isSeen(3, 180, true));
        assertFalse(m_rules.isSeen(3.1, 180, true));
    }

    @Test
    void aSilencerShortensTheNoise()
    {
        assertEquals(100, m_rules.noise("ACR", List.of("Poignee_Tactique")));
        assertEquals(20, m_rules.noise("ACR", List.of("Poignee_Tactique", "Silencieux_Fusil_Assaut")));
    }

    @Test
    void someWeaponsAreSilentWithoutASilencer()
    {
        assertEquals(20, m_rules.noise("ASVAL", List.of()));
        assertEquals(20, m_rules.noise("TACCrossbow", List.of()));
    }
}
