package fr.byxis.fireland.survival.injury;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class FallListenerTest
{
    private InjuryFixture m_fixture;
    private PlayerMock m_anna;
    private double m_dice;
    private boolean m_isInNest;

    @BeforeEach
    void setUp()
    {
        m_fixture = new InjuryFixture();
        m_anna = m_fixture.join("Anna");
        Listener listener = new FallListener(m_fixture.injuries(), new InjuryRules(InjuryFixture.SETTINGS, () -> m_dice),
                player -> m_isInNest);
        m_fixture.server().getPluginManager().registerEvents(listener, MockBukkit.createMockPlugin());
    }

    @AfterEach
    void tearDown()
    {
        m_fixture.close();
    }

    private double hurt(DamageCause _cause, DamageType _type, double _damage)
    {
        EntityDamageEvent event = new EntityDamageEvent(m_anna, _cause, DamageSource.builder(_type).build(), _damage);
        event.callEvent();
        return event.getDamage();
    }

    private double fall(double _damage)
    {
        return hurt(DamageCause.FALL, DamageType.FALL, _damage);
    }

    private Block feet()
    {
        return m_anna.getLocation().getBlock();
    }

    @Test
    void aFallBreaksTheLegAndAnnouncesIt()
    {
        double damage = fall(4);

        assertEquals(5, damage);
        assertTrue(m_fixture.isLegBroken(m_anna));
        assertTrue(m_anna.hasPotionEffect(PotionEffectType.OOZING));
        assertEquals(List.of("injury.leg-broken"), InjuryFixture.read(m_anna));
        assertEquals(m_anna, assertInstanceOf(LegBrokenEvent.class, m_fixture.events().events().getLast()).getPlayer());
    }

    @Test
    void theDiceCanSaveTheLeg()
    {
        m_dice = 0.5;

        fall(4);

        assertFalse(m_fixture.isLegBroken(m_anna));
    }

    @Test
    void aBrokenLegDoesNotBreakAgain()
    {
        fall(4);
        fall(4);

        assertEquals(1, m_fixture.events().events().size());
    }

    @ParameterizedTest
    @EnumSource(value = Material.class, names = {"OAK_LEAVES", "PALE_OAK_LEAVES", "FLOWERING_AZALEA_LEAVES"})
    void leavesBreakTheFall(Material _leaves)
    {
        feet().getRelative(0, -1, 0).setType(_leaves);

        assertEquals(2.5, fall(4));
    }

    @Test
    void wheatOnItsFarmlandBreaksTheFall()
    {
        feet().setType(Material.FARMLAND);
        feet().getRelative(0, 1, 0).setType(Material.WHEAT);

        assertEquals(2.5, fall(4));
    }

    @Test
    void aFallInANestKeepsItsDamageAndTheLeg()
    {
        m_isInNest = true;

        assertEquals(4, fall(4));
        assertFalse(m_fixture.isLegBroken(m_anna));
    }

    @Test
    void anotherDamageDoesNothing()
    {
        assertEquals(4, hurt(DamageCause.FIRE, DamageType.IN_FIRE, 4));
        assertFalse(m_fixture.isLegBroken(m_anna));
    }

    @Test
    void aRefusedFallDoesNothing()
    {
        EntityDamageEvent event = new EntityDamageEvent(m_anna, DamageCause.FALL,
                DamageSource.builder(DamageType.FALL).build(), 4);
        event.setCancelled(true);

        event.callEvent();

        assertEquals(4, event.getDamage());
        assertFalse(m_fixture.isLegBroken(m_anna));
    }

    @Test
    void aDeadlyFallBreaksNothing()
    {
        fall(100);

        assertFalse(m_fixture.isLegBroken(m_anna));
        assertEquals(List.of(), InjuryFixture.read(m_anna));
    }

    @Test
    void theDeathHeals()
    {
        m_fixture.injuries().breakLeg(m_anna);

        m_anna.setHealth(0);

        assertFalse(m_fixture.isLegBroken(m_anna));
        assertFalse(m_anna.hasPotionEffect(PotionEffectType.OOZING));
    }
}
