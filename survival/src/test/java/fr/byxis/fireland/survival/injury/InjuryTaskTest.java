package fr.byxis.fireland.survival.injury;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InjuryTaskTest
{
    private InjuryFixture m_fixture;
    private InjuryFixture.ShakenPlayer m_anna;
    private InjuryTask m_task;

    @BeforeEach
    void setUp()
    {
        m_fixture = new InjuryFixture();
        m_anna = m_fixture.join("Anna");
        m_task = new InjuryTask(m_fixture.injuries());
    }

    @AfterEach
    void tearDown()
    {
        m_fixture.close();
    }

    private void run()
    {
        m_task.run(List.of(m_anna));
    }

    @Test
    void slowsABrokenLegAndShakesTheScreenWithoutDamage()
    {
        double health = m_anna.getHealth();
        m_fixture.injuries().breakLeg(m_anna);

        run();

        assertEquals(3, m_anna.getPotionEffect(PotionEffectType.SLOWNESS).getAmplifier());
        assertEquals(1, m_anna.shakes());
        assertEquals(health, m_anna.getHealth());
    }

    @Test
    void givesBackTheIconThatMilkRemoved()
    {
        m_fixture.injuries().breakLeg(m_anna);
        m_anna.removePotionEffect(PotionEffectType.OOZING);

        run();

        assertTrue(m_anna.hasPotionEffect(PotionEffectType.OOZING));
    }

    @Test
    void leavesTheHealthyPlayers()
    {
        run();

        assertTrue(m_anna.getActivePotionEffects().isEmpty());
    }

    @Test
    void leavesTheStaffInCreative()
    {
        m_fixture.injuries().breakLeg(m_anna);
        m_anna.setGameMode(GameMode.CREATIVE);

        run();

        assertTrue(m_fixture.isLegBroken(m_anna));
        assertFalse(m_anna.hasPotionEffect(PotionEffectType.OOZING));
        assertFalse(m_anna.hasPotionEffect(PotionEffectType.SLOWNESS));
    }
}
