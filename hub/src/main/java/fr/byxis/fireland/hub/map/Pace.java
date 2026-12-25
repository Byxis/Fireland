package fr.byxis.fireland.hub.map;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.Executor;
import java.util.function.LongSupplier;

/**
 * Spreads a long work over the ticks of the main thread. The steps run in the order in which they come, as long as the tick
 * still has some time. Call every method on the main thread.
 */
class Pace implements Executor
{
    private final Queue<Runnable> m_steps = new ArrayDeque<>();
    private final Executor m_nextTick;
    private final long m_budget;
    private final LongSupplier m_clock;
    private boolean m_isPlanned;

    /**
     * Create the pace.
     *
     * @param _nextTick runs a task on the main thread, at the next tick
     * @param _budget   the time that the work can take in each tick. With none, there is one step in each tick
     * @param _clock    the current time, in nanoseconds
     */
    Pace(Executor _nextTick, Duration _budget, LongSupplier _clock)
    {
        this.m_nextTick = _nextTick;
        this.m_budget = _budget.toNanos();
        this.m_clock = _clock;
    }

    /**
     * Add a step. It never runs before the end of this call.
     *
     * @param _step the step
     */
    @Override
    public void execute(Runnable _step)
    {
        m_steps.add(_step);
        if (!m_isPlanned)
        {
            m_isPlanned = true;
            m_nextTick.execute(this::runTick);
        }
    }

    private void runTick()
    {
        long start = m_clock.getAsLong();
        do
        {
            m_steps.remove().run();
        }
        while (!m_steps.isEmpty() && m_clock.getAsLong() - start < m_budget);
        m_isPlanned = !m_steps.isEmpty();
        if (m_isPlanned)
        {
            m_nextTick.execute(this::runTick);
        }
    }
}
