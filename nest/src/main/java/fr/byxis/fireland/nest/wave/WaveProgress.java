package fr.byxis.fireland.nest.wave;

import fr.byxis.fireland.nest.definition.Wave;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * What is left in one wave, and when the next monster appears. The time is counted in ticks.
 */
class WaveProgress
{
    static final int TICKS_PER_SECOND = 20;

    private final double m_delayFactor;
    private final Set<UUID> m_alive = new HashSet<>();
    private int m_left;
    private double m_delay;
    private long m_next;

    WaveProgress(Wave _wave, int _monsters, long _now)
    {
        this.m_delayFactor = _wave.delayFactor();
        this.m_left = _monsters;
        this.m_delay = _wave.delay() * TICKS_PER_SECOND;
        this.m_next = _now + Math.round(_wave.firstDelay() * TICKS_PER_SECOND);
    }

    boolean isMonsterDue(long _now)
    {
        return m_left > 0 && _now >= m_next;
    }

    /**
     * Count a monster that had to appear, even if the game refused it. The next one waits a tick at least.
     *
     * @param _now the current tick
     */
    void countMonster(long _now)
    {
        m_left--;
        m_next = _now + Math.max(1, Math.round(m_delay));
        m_delay *= m_delayFactor;
    }

    void follow(UUID _monster)
    {
        m_alive.add(_monster);
    }

    boolean forget(UUID _monster)
    {
        return m_alive.remove(_monster);
    }

    Set<UUID> alive()
    {
        return Set.copyOf(m_alive);
    }

    boolean isOver()
    {
        return m_left == 0 && m_alive.isEmpty();
    }
}
