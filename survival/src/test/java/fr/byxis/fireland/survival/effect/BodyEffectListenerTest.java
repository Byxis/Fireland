package fr.byxis.fireland.survival.effect;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class BodyEffectListenerTest
{
    private final BodyEffectListener m_listener = new BodyEffectListener();
    private ServerMock m_server;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private boolean isCancelled(EntityType _type, CreatureSpawnEvent.SpawnReason _reason)
    {
        LivingEntity entity = (LivingEntity) m_server.addSimpleWorld("world")
                .spawnEntity(m_server.getWorld("world").getSpawnLocation(), _type);
        CreatureSpawnEvent event = new CreatureSpawnEvent(entity, _reason);
        m_listener.onSpawn(event);
        return event.isCancelled();
    }

    @Test
    void stopsTheSilverfishOfTheInfection()
    {
        assertTrue(isCancelled(EntityType.SILVERFISH, CreatureSpawnEvent.SpawnReason.POTION_EFFECT));
    }

    @Test
    void stopsTheSlimesOfTheBrokenLeg()
    {
        assertTrue(isCancelled(EntityType.SLIME, CreatureSpawnEvent.SpawnReason.POTION_EFFECT));
    }

    @Test
    void leavesTheOtherSpawns()
    {
        assertFalse(isCancelled(EntityType.SILVERFISH, CreatureSpawnEvent.SpawnReason.SPAWNER_EGG));
    }
}
