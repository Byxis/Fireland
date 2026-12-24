package fr.byxis.fireland.survival.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ArmorListenerTest
{
    private final ArmorListener m_listener = new ArmorListener(new DamageReduction(Map.of("chainmail_boots", 10.0)),
            new DamageReduction(Map.of("iron_helmet", 50.0)));
    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        m_player = MockBukkit.mock().addPlayer();
        m_player.getInventory().setBoots(new ItemStack(Material.CHAINMAIL_BOOTS));
        m_player.getInventory().setHelmet(new ItemStack(Material.IRON_HELMET));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private double damage(Entity _victim, DamageCause _cause)
    {
        EntityDamageEvent event = new EntityDamageEvent(_victim, _cause,
                DamageSource.builder(DamageType.GENERIC).build(), 100);
        m_listener.onDamage(event);
        return event.getDamage();
    }

    @ParameterizedTest
    @EnumSource(value = DamageCause.class, names = {"FIRE", "FIRE_TICK", "LAVA", "HOT_FLOOR", "CAMPFIRE"})
    void reducesTheFire(DamageCause _cause)
    {
        assertEquals(90, damage(m_player, _cause));
    }

    @Test
    void reducesTheWither()
    {
        assertEquals(50, damage(m_player, DamageCause.WITHER));
    }

    @Test
    void leavesTheOtherDamage()
    {
        assertEquals(100, damage(m_player, DamageCause.FALL));
    }

    @Test
    void onlyProtectsPlayers()
    {
        assertEquals(100, damage(m_player.getWorld().spawnEntity(m_player.getLocation(), EntityType.ZOMBIE),
                DamageCause.FIRE));
    }
}
