package fr.byxis.fireland.survival.stealth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.InstantSource;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ShotNoiseTest
{
    private static final double NEVER = 0.1;
    private static final double ALWAYS = 0.09;

    private ServerMock m_server;
    private PlayerMock m_shooter;
    private Traces m_traces;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_shooter = m_server.addPlayer();
        m_traces = new Traces(StealthFixture.SETTINGS.traceDurations(), InstantSource.system());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private Mob spawn(EntityType _type, double _x, double _z)
    {
        return (Mob) m_shooter.getWorld().spawnEntity(m_shooter.getLocation().add(_x, 0, _z), _type);
    }

    private void fire(double _dice)
    {
        new ShotNoise(m_traces, new Monsters(StealthFixture.SETTINGS.otherMonsters()), () -> _dice).spread(m_shooter, 100);
    }

    private LivingEntity targetAfterShot(Mob _monster, LivingEntity _target)
    {
        _monster.setTarget(_target);
        fire(NEVER);
        return _monster.getTarget();
    }

    @Test
    void bringsTheMonstersThatHearIt()
    {
        Mob zombie = spawn(EntityType.ZOMBIE, 99, 0);
        Mob tooFar = spawn(EntityType.ZOMBIE, 80, 80);
        Mob cow = spawn(EntityType.COW, 5, 0);

        fire(NEVER);

        assertEquals(m_shooter, zombie.getTarget());
        assertNull(tooFar.getTarget());
        assertNull(cow.getTarget());
    }

    @Test
    void makesTheShooterNoticed()
    {
        fire(NEVER);

        assertTrue(m_traces.isFresh(m_shooter.getUniqueId(), Trace.SHOT));
    }

    @Test
    void aMonsterKeepsACloserPrey()
    {
        PlayerMock closer = m_server.addPlayer();
        closer.teleport(m_shooter.getLocation().add(30, 0, 0));
        PlayerMock farther = m_server.addPlayer();
        farther.teleport(m_shooter.getLocation().add(90, 0, 0));

        assertEquals(closer, targetAfterShot(spawn(EntityType.ZOMBIE, 40, 0), closer));
        assertEquals(m_shooter, targetAfterShot(spawn(EntityType.ZOMBIE, 40, 0), farther));
    }

    @Test
    void aMonsterLeavesACreatureForTheShooter()
    {
        assertEquals(m_shooter, targetAfterShot(spawn(EntityType.ZOMBIE, 40, 0), spawn(EntityType.SILVERFISH, 41, 0)));
    }

    @Test
    void aMonsterSometimesCriesFromFar()
    {
        spawn(EntityType.ZOMBIE, 61, 0);

        fire(ALWAYS);

        assertEquals(ShotNoise.CRY, m_shooter.getHeardSounds().getFirst().getSound());
    }

    @Test
    void aMonsterOftenStaysSilent()
    {
        spawn(EntityType.ZOMBIE, 61, 0);

        fire(NEVER);

        assertTrue(m_shooter.getHeardSounds().isEmpty());
    }

    @Test
    void aCloseMonsterNeverCries()
    {
        spawn(EntityType.ZOMBIE, 60, 0);

        fire(ALWAYS);

        assertTrue(m_shooter.getHeardSounds().isEmpty());
    }
}
