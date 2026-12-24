package fr.byxis.fireland.survival.hallucination;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.byxis.fireland.survival.SurvivalServer;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HallucinationRulesTest
{
    private final ConfigurationSection m_values =
            SurvivalServer.shippedFile("infections.yml").getConfigurationSection("hallucinations");

    private Optional<Hallucination> next(double _progress, Double... _dice)
    {
        Deque<Double> dice = new ArrayDeque<>(Arrays.asList(_dice));
        return new HallucinationRules(HallucinationSettings.from(m_values), dice::removeFirst).next(_progress);
    }

    @ParameterizedTest
    @CsvSource({"0.39, 0, false", "0.4, 0.099, true", "0.4, 0.1, false", "0.7, 0.224, true", "0.7, 0.226, false",
        "1, 0.349, true", "1, 0.351, false"})
    void theyBeginLateAndComeMoreAndMoreOften(double _progress, double _dice, boolean _isImagined)
    {
        assertEquals(_isImagined, next(_progress, _dice, 0.5).isPresent());
    }

    @Test
    void oneInThreeIsACreature()
    {
        assertEquals(Optional.of(Hallucination.PHANTOM), next(0.5, 0.0, 0.34));
        assertEquals(Optional.of(Hallucination.FOOTSTEPS), next(0.5, 0.0, 0.35));
    }

    @Test
    void theStaffCanTurnThemOff()
    {
        m_values.set("enabled", false);

        assertEquals(Optional.empty(), next(1, 0.0, 0.0));
    }

    @Test
    void aFileWithOneValueKeepsTheOthers()
    {
        YamlConfiguration file = new YamlConfiguration();
        file.set("hallucinations.start", 0);
        file.setDefaults(SurvivalServer.shippedFile("infections.yml"));

        HallucinationSettings settings = HallucinationSettings.from(file.getConfigurationSection("hallucinations"));

        assertEquals(new HallucinationSettings(true, 0, 0.1, 0.35, 0.35, EntityType.ZOMBIE, Duration.ofSeconds(4)), settings);
    }

    @Test
    void refusesWhatCannotBeImagined()
    {
        for (String wrong : List.of("arrow", "player", "infecte"))
        {
            m_values.set("creature", wrong);

            assertThrows(IllegalArgumentException.class, () -> HallucinationSettings.from(m_values));
        }
    }

    @Test
    void refusesAStartThatLeavesNoTime()
    {
        m_values.set("start", 1);

        assertThrows(IllegalArgumentException.class, () -> HallucinationSettings.from(m_values));
    }
}
