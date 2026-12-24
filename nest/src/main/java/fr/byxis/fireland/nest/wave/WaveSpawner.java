package fr.byxis.fireland.nest.wave;

import fr.byxis.fireland.nest.definition.Wave;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * Every wave that is running. Call every method on the main thread.
 */
public class WaveSpawner
{
    private final WaveSizes m_sizes;
    private final Monsters m_monsters;
    private final Consumer<String> m_console;
    private final Logger m_logger;
    private final Map<WaveId, ActiveWave> m_waves = new HashMap<>();
    private long m_now;

    /**
     * Create the service, without any wave.
     *
     * @param _sizes    how the size of the group changes the number of monsters
     * @param _monsters the monsters
     * @param _console  runs a command as the console
     * @param _logger   reports a monster that could not appear
     */
    public WaveSpawner(WaveSizes _sizes, Monsters _monsters, Consumer<String> _console, Logger _logger)
    {
        this.m_sizes = _sizes;
        this.m_monsters = _monsters;
        this.m_console = _console;
        this.m_logger = _logger;
    }

    /**
     * Start a wave.
     *
     * @param _id      which one
     * @param _wave    its monsters and its actions
     * @param _players the size of the group now, or 0 for a test without group
     * @return false if this wave is already running
     */
    public boolean start(WaveId _id, Wave _wave, int _players)
    {
        if (m_waves.containsKey(_id))
        {
            return false;
        }
        WaveProgress progress = new WaveProgress(_wave, m_sizes.countMonsters(_wave, _players), m_now);
        m_waves.put(_id, new ActiveWave(_id, _wave, progress, m_monsters, m_console, m_logger));
        return true;
    }

    /**
     * Get the running waves of a nest.
     *
     * @param _nest the identifier of the nest
     * @return the names of the waves, sorted
     */
    public List<String> running(String _nest)
    {
        return m_waves.keySet().stream().filter(id -> id.nest().equals(_nest)).map(WaveId::wave).sorted().toList();
    }

    /**
     * Stop a wave: nothing more appears, its monsters are removed and its actions never run.
     *
     * @param _id which one
     * @return false if this wave is not running
     */
    public boolean stop(WaveId _id)
    {
        return stopIf(_id::equals);
    }

    /**
     * Stop all the waves of a nest.
     *
     * @param _nest the identifier of the nest
     */
    public void stopAll(String _nest)
    {
        stopIf(id -> id.nest().equals(_nest));
    }

    /**
     * Stop every wave, for example when the server stops.
     */
    public void stopAll()
    {
        stopIf(id -> true);
    }

    /**
     * Make the monsters appear and run the actions that are due. Call it at each tick.
     */
    public void tick()
    {
        m_now++;
        for (Map.Entry<WaveId, ActiveWave> wave : List.copyOf(m_waves.entrySet()))
        {
            wave.getValue().tick(m_now);
            if (wave.getValue().isOver())
            {
                m_waves.remove(wave.getKey(), wave.getValue());
            }
        }
    }

    /**
     * Tell that a monster is no longer there, killed or not.
     *
     * @param _monster the monster, which may belong to no wave
     */
    public void forget(UUID _monster)
    {
        m_waves.values().forEach(wave -> wave.forget(_monster));
    }

    private boolean stopIf(Predicate<WaveId> _isStopped)
    {
        List<WaveId> stopped = m_waves.keySet().stream().filter(_isStopped).toList();
        stopped.forEach(id -> m_waves.remove(id).stop());
        return !stopped.isEmpty();
    }
}
