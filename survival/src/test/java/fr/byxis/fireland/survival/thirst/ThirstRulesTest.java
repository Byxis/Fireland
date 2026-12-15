package fr.byxis.fireland.survival.thirst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ThirstRulesTest
{
    private static final Instant NOW = Instant.parse("2027-01-01T12:00:00Z");
    private static final ThirstSettings SETTINGS = new ThirstSettings(
            Map.of(Movement.STILL, 0.0, Movement.WALKING, 0.05, Movement.RUNNING, 0.2, Movement.RUNNING_IN_AIR, 0.4),
            10, 35, 10, 0.5, 0.05,
            List.of(Duration.ofMinutes(45), Duration.ofMinutes(30), Duration.ofMinutes(15)));

    private final ThirstRules m_rules = new ThirstRules(SETTINGS, () -> 0.5);

    private static Thirst at(double _level)
    {
        return new Thirst(_level, null);
    }

    @Test
    void eachMovementCostsItsOwnAmount()
    {
        assertEquals(50, m_rules.move(at(50), Movement.STILL).level());
        assertEquals(49.95, m_rules.move(at(50), Movement.WALKING).level());
        assertEquals(49.8, m_rules.move(at(50), Movement.RUNNING).level());
        assertEquals(49.6, m_rules.move(at(50), Movement.RUNNING_IN_AIR).level());
    }

    @Test
    void neverGoesBelowZero()
    {
        assertEquals(0, m_rules.move(at(0.1), Movement.RUNNING_IN_AIR).level());
    }

    @Test
    void cleanWaterGivesMoreThanDirtyWater()
    {
        assertEquals(85, m_rules.drink(at(50), true).level());
        assertEquals(60, m_rules.drink(at(50), false).level());
    }

    @Test
    void neverGoesAboveTheMaximum()
    {
        assertEquals(Thirst.MAXIMUM, m_rules.drink(at(90), true).level());
    }

    @Test
    void stopsTheHealthAtTenAndBelow()
    {
        assertFalse(m_rules.canRegenerate(at(10)));
        assertTrue(m_rules.canRegenerate(at(10.01)));
    }

    @Test
    void hurtsOnlyWithAnEmptyGauge()
    {
        assertTrue(m_rules.isParched(at(0)));
        assertFalse(m_rules.isParched(at(0.01)));
    }

    @Test
    void throwsTheDiceForEachEffectOfDirtyWater()
    {
        assertEquals(new ThirstRules.DirtyWater(true, true), new ThirstRules(SETTINGS, () -> 0.04).throwDirtyWater());
        assertEquals(new ThirstRules.DirtyWater(true, false), new ThirstRules(SETTINGS, () -> 0.05).throwDirtyWater());
        assertEquals(new ThirstRules.DirtyWater(false, false), m_rules.throwDirtyWater());
    }

    @Test
    void purifiesOnlyWithAPermission()
    {
        assertEquals(Optional.empty(), m_rules.purify(Thirst.FULL, 0, NOW));
    }

    @Test
    void waitsTheDelayOfTheBestPermission()
    {
        assertEquals(NOW.plus(Duration.ofMinutes(45)), m_rules.purify(Thirst.FULL, 1, NOW).orElseThrow().nextPurification());
        assertEquals(NOW.plus(Duration.ofMinutes(15)), m_rules.purify(Thirst.FULL, 3, NOW).orElseThrow().nextPurification());
    }

    @Test
    void refusesASecondPurificationTooSoon()
    {
        Thirst purified = m_rules.purify(Thirst.FULL, 2, NOW).orElseThrow();

        assertEquals(Optional.empty(), m_rules.purify(purified, 2, NOW.plus(Duration.ofMinutes(29))));
        assertFalse(m_rules.isPurificationReady(purified, NOW.plus(Duration.ofMinutes(29))));
        assertTrue(m_rules.isPurificationReady(purified, NOW.plus(Duration.ofMinutes(30))));
        assertTrue(m_rules.purify(purified, 2, NOW.plus(Duration.ofMinutes(30))).isPresent());
    }

    @Test
    void readsTheShippedFile()
    {
        YamlConfiguration file = YamlConfiguration.loadConfiguration(new InputStreamReader(
                ThirstRulesTest.class.getClassLoader().getResourceAsStream("thirst.yml"), StandardCharsets.UTF_8));

        assertEquals(SETTINGS, ThirstSettings.from(file));
    }
}
