package fr.byxis.fireland.nest.wave;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.nest.definition.Wave;
import fr.byxis.fireland.nest.definition.WaveAction;
import io.papermc.paper.math.FinePosition;
import io.papermc.paper.math.Position;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class WaveSpawnerTest
{
    private static final WaveId ROOM = new WaveId("crypte", "room1");
    private static final WaveAction DOOR = new WaveAction.Command("open door");

    private final List<UUID> m_alive = new ArrayList<>();
    private final List<Integer> m_spawnTicks = new ArrayList<>();
    private final List<String> m_commands = new ArrayList<>();
    private final WaveSpawner m_waves = new WaveSpawner(new WaveSizes(List.of(1.0, 2.0)), new FakeMonsters(),
            this::runCommand, Logger.getAnonymousLogger());
    private Runnable m_onCommand = () ->
    {
    };
    private boolean m_isSpawnRefused;
    private int m_now;

    private static Wave wave(int _amount, double _firstDelay, double _delay, double _factor, WaveAction... _actions)
    {
        return new Wave("Infecte", _amount, true, Position.FINE_ZERO, _firstDelay, _delay, _factor, List.of(_actions));
    }

    private void runCommand(String _line)
    {
        m_commands.add(_line);
        m_onCommand.run();
    }

    private void tick(int _ticks)
    {
        for (int i = 0; i < _ticks; i++)
        {
            m_now++;
            m_waves.tick();
        }
    }

    private void killAll()
    {
        List.copyOf(m_alive).forEach(m_waves::forget);
        m_alive.clear();
    }

    @Test
    void makesTheMonstersAppearOneAfterTheOther()
    {
        m_waves.start(ROOM, wave(3, 2, 0.5, 1), 1);

        tick(100);

        assertEquals(List.of(40, 50, 60), m_spawnTicks);
    }

    @Test
    void makesOneMonsterAppearEachTickWithoutDelay()
    {
        m_waves.start(ROOM, wave(3, 0, 0, 1), 1);

        tick(10);

        assertEquals(List.of(1, 2, 3), m_spawnTicks);
    }

    @Test
    void shortensEachDelayWithTheFactor()
    {
        m_waves.start(ROOM, wave(4, 1, 5, 0.9), 1);

        tick(400);

        assertEquals(List.of(20, 120, 210, 291), m_spawnTicks);
    }

    @Test
    void followsTheSizeOfTheGroup()
    {
        m_waves.start(ROOM, wave(3, 0, 0, 1), 2);

        tick(10);

        assertEquals(6, m_spawnTicks.size());
    }

    @Test
    void opensTheDoorWhenNothingIsLeft()
    {
        m_waves.start(ROOM, wave(2, 0, 1, 1, DOOR), 1);
        tick(5);
        killAll();
        tick(5);
        assertEquals(List.of(), m_commands, "a monster still has to appear");
        tick(20);
        assertEquals(List.of(), m_commands, "the last monster is alive");

        killAll();
        tick(1);

        assertEquals(List.of("open door"), m_commands);
        assertFalse(m_waves.stop(ROOM), "the wave is over");
    }

    @Test
    void opensTheDoorWhenTheLastMonsterCannotAppear()
    {
        m_isSpawnRefused = true;
        m_waves.start(ROOM, wave(2, 0, 0, 1, DOOR), 1);

        tick(3);

        assertEquals(List.of("open door"), m_commands);
    }

    @Test
    void waitsBetweenTwoActions()
    {
        m_isSpawnRefused = true;
        m_waves.start(ROOM, wave(1, 0, 0, 1, DOOR, new WaveAction.Pause(Duration.ofSeconds(2)),
                new WaveAction.Command("say Next room")), 1);

        tick(40);
        assertEquals(List.of("open door"), m_commands);
        tick(1);

        assertEquals(List.of("open door", "say Next room"), m_commands);
    }

    @Test
    void stopsBeforeTheLastMonster()
    {
        m_waves.start(ROOM, wave(3, 0, 1, 1, DOOR), 1);
        tick(5);

        assertTrue(m_waves.stop(ROOM));
        tick(100);

        assertEquals(1, m_spawnTicks.size());
        assertEquals(List.of(), m_alive);
        assertEquals(List.of(), m_commands);
    }

    @Test
    void stopsDuringThePauseOfAnAction()
    {
        m_isSpawnRefused = true;
        m_waves.start(ROOM, wave(1, 0, 0, 1, new WaveAction.Pause(Duration.ofSeconds(1)), DOOR), 1);
        tick(5);

        m_waves.stopAll("crypte");
        tick(100);

        assertEquals(List.of(), m_commands);
    }

    @Test
    void anActionThatResetsTheNestStopsTheNextOnes()
    {
        m_isSpawnRefused = true;
        m_onCommand = () -> m_waves.stopAll("crypte");
        m_waves.start(ROOM, wave(1, 0, 0, 1, DOOR, DOOR), 1);

        tick(5);

        assertEquals(List.of("open door"), m_commands);
    }

    @Test
    void anActionCanStartAnotherWave()
    {
        m_isSpawnRefused = true;
        WaveId next = new WaveId("crypte", "room2");
        m_onCommand = () -> m_waves.start(next, wave(1, 0, 0, 1), 1);
        m_waves.start(ROOM, wave(1, 0, 0, 1, DOOR), 1);

        tick(5);

        assertEquals(2, m_spawnTicks.size());
    }

    @Test
    void ignoresAWaveThatIsAlreadyRunning()
    {
        assertTrue(m_waves.start(ROOM, wave(1, 0, 0, 1), 1));
        assertFalse(m_waves.start(ROOM, wave(1, 0, 0, 1), 1));

        tick(5);

        assertEquals(1, m_spawnTicks.size());
    }

    @Test
    void twoNestsCanHaveTheSameNameOfWave()
    {
        WaveId other = new WaveId("abysses", "room1");
        m_waves.start(ROOM, wave(1, 0, 0, 1), 1);
        assertTrue(m_waves.start(other, wave(1, 0, 0, 1), 1));

        m_waves.stopAll("crypte");

        assertTrue(m_waves.stop(other));
    }

    @Test
    void canStartAgainAfterAStop()
    {
        m_waves.start(ROOM, wave(2, 0, 1, 1, DOOR), 1);
        tick(5);
        m_waves.stop(ROOM);

        assertTrue(m_waves.start(ROOM, wave(2, 0, 1, 1, DOOR), 1));
        tick(25);

        assertEquals(2, m_alive.size());
    }

    private final class FakeMonsters implements Monsters
    {
        @Override
        public Optional<UUID> spawn(String _type, FinePosition _at)
        {
            m_spawnTicks.add(m_now);
            if (m_isSpawnRefused)
            {
                return Optional.empty();
            }
            UUID monster = UUID.randomUUID();
            m_alive.add(monster);
            return Optional.of(monster);
        }

        @Override
        public void remove(UUID _monster)
        {
            m_alive.remove(_monster);
            m_waves.forget(_monster);
        }
    }
}
