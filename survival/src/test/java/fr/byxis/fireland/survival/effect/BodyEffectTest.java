package fr.byxis.fireland.survival.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
    void leavesTheOtherEffects()
    {
        BodyEffect.THIRST.display(m_player, true);
        BodyEffect.INFECTION.display(m_player, true);

        BodyEffect.INFECTION.display(m_player, false);

        assertNotNull(m_player.getPotionEffect(PotionEffectType.UNLUCK));
        assertNull(m_player.getPotionEffect(PotionEffectType.INFESTED));
    }
}
