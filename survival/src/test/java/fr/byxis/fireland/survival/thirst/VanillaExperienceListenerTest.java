package fr.byxis.fireland.survival.thirst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;
import java.util.ArrayList;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.event.block.BlockExpEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class VanillaExperienceListenerTest
{
    private final VanillaExperienceListener m_listener = new VanillaExperienceListener();
    private WorldMock m_world;
    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        m_world = server.addSimpleWorld("world");
        m_player = server.addPlayer();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void aCreatureThatDiesDropsNoExperience()
    {
        EntityDeathEvent event = new EntityDeathEvent(m_player,
                DamageSource.builder(DamageType.GENERIC).build(), new ArrayList<>(), 5);

        m_listener.onDeath(event);

        assertEquals(0, event.getDroppedExp());
    }

    @Test
    void aBlockGivesNoExperience()
    {
        BlockExpEvent event = new BlockExpEvent(m_world.getBlockAt(0, 0, 0), 5);

        m_listener.onBlock(event);

        assertEquals(0, event.getExpToDrop());
    }

    @Test
    void anOrbThatAPlayerTouchesDisappears()
    {
        ExperienceOrb orb = m_world.spawn(m_player.getLocation(), ExperienceOrb.class);
        PlayerPickupExperienceEvent event = new PlayerPickupExperienceEvent(m_player, orb);

        m_listener.onPickup(event);

        assertTrue(event.isCancelled());
        assertFalse(orb.isValid());
    }
}
