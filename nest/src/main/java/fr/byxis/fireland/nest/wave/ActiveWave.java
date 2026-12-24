package fr.byxis.fireland.nest.wave;

import fr.byxis.fireland.nest.definition.Wave;
import fr.byxis.fireland.nest.definition.WaveAction;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A wave that started: first its monsters, then its actions.
 */
class ActiveWave
{
    private final WaveId m_id;
    private final Wave m_wave;
    private final WaveProgress m_progress;
    private final Monsters m_monsters;
    private final Consumer<String> m_console;
    private final Logger m_logger;
    private final Deque<WaveAction> m_actions;
    private long m_pauseEnd;
    private boolean m_isStopped;

    ActiveWave(WaveId _id, Wave _wave, WaveProgress _progress, Monsters _monsters, Consumer<String> _console,
            Logger _logger)
    {
        this.m_id = _id;
        this.m_wave = _wave;
        this.m_progress = _progress;
        this.m_monsters = _monsters;
        this.m_console = _console;
        this.m_logger = _logger;
        this.m_actions = new ArrayDeque<>(_wave.actions());
    }

    void tick(long _now)
    {
        if (m_progress.isMonsterDue(_now))
        {
            m_progress.countMonster(_now);
            spawn();
        }
        while (m_progress.isOver() && !isOver() && _now >= m_pauseEnd)
        {
            run(m_actions.remove(), _now);
        }
    }

    boolean isOver()
    {
        return m_isStopped || m_progress.isOver() && m_actions.isEmpty();
    }

    void forget(UUID _monster)
    {
        m_progress.forget(_monster);
    }

    /**
     * End the wave without its actions, and remove its monsters.
     */
    void stop()
    {
        m_isStopped = true;
        m_progress.alive().forEach(m_monsters::remove);
    }

    private void spawn()
    {
        Optional<UUID> monster = m_monsters.spawn(m_wave.monster(), m_wave.at());
        monster.ifPresentOrElse(m_progress::follow, () -> m_logger.log(Level.WARNING,
                "The wave {0} could not make {1} appear at {2}, so it counts as killed",
                new Object[] {m_id, m_wave.monster(), m_wave.at()}));
    }

    private void run(WaveAction _action, long _now)
    {
        switch (_action)
        {
            case WaveAction.Command(String line) -> m_console.accept(line);
            case WaveAction.Pause(Duration length) ->
                    m_pauseEnd = _now + length.toSeconds() * WaveProgress.TICKS_PER_SECOND;
        }
    }
}
