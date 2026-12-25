package fr.byxis.fireland.survival.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Duration;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BodyEffectTest
{
    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        m_player = server.addPlayer();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void showsAnEndlessIconWithoutParticles()
    {
        BodyEffect.THIRST.display(m_player, true);

        PotionEffect effect = m_player.getPotionEffect(PotionEffectType.UNLUCK);
        assertNotNull(effect);
        assertEquals(PotionEffect.INFINITE_DURATION, effect.getDuration());
        assertFalse(effect.hasParticles());
    }

    @Test
    void takesTheIconAway()
    {
        BodyEffect.THIRST.display(m_player, true);

        BodyEffect.THIRST.display(m_player, false);

        assertNull(m_player.getPotionEffect(PotionEffectType.UNLUCK));
    }

    @Test
    void showsTheTimeLeft()
    {
        BodyEffect.VACCINATED.display(m_player, Duration.ofMinutes(10));

        PotionEffect effect = m_player.getPotionEffect(PotionEffectType.LUCK);
        assertEquals(12_000, effect.getDuration());
        assertFalse(effect.hasParticles());
    }

    @Test
    void countsAStartedTickAsAWholeOne()
    {
        BodyEffect.VACCINATED.display(m_player, Duration.ofMinutes(10).minusMillis(3));

        assertEquals(12_000, m_player.getPotionEffect(PotionEffectType.LUCK).getDuration());
    }

    @ParameterizedTest
    @CsvSource({"300, 6000", "599, 12000", "700, 14000"})
    void correctsOnlyAWrongTime(int _secondsLeft, int _shown)
    {
        BodyEffect.VACCINATED.display(m_player, Duration.ofMinutes(10));

        BodyEffect.VACCINATED.display(m_player, Duration.ofSeconds(_secondsLeft));

        assertEquals(_shown, m_player.getPotionEffect(PotionEffectType.LUCK).getDuration());
    }

    @Test
    void hidesAStateThatEnded()
    {
        BodyEffect.VACCINATED.display(m_player, Duration.ofMinutes(10));

        BodyEffect.VACCINATED.display(m_player, Duration.ZERO);

        assertNull(m_player.getPotionEffect(PotionEffectType.LUCK));
    }

    @Test
    void leavesTheOtherEffects()
    {
        BodyEffect.THIRST.display(m_player, true);
        BodyEffect.INFECTION.display(m_player, true);

        BodyEffect.INFECTION.display(m_player, false);

        assertNotNull(m_player.getPotionEffect(PotionEffectType.UNLUCK));
        assertNull(m_player.getPotionEffect(PotionEffectType.INFESTED));
    }
}
