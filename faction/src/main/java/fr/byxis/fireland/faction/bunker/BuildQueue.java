package fr.byxis.fireland.faction.bunker;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Does long works one after the other, a few milliseconds at each tick, so the server never stops for them.
 */
class BuildQueue
{
    private final long m_budget;
    private final LongSupplier m_nanoseconds;
    private final Deque<Supplier<Progress>> m_works = new ArrayDeque<>();

    /**
     * Create the queue.
     *
     * @param _budget      the time that the works can take at each tick
     * @param _nanoseconds a clock that never goes back
     */
    BuildQueue(Duration _budget, LongSupplier _nanoseconds)
    {
        this.m_budget = _budget.toNanos();
        this.m_nanoseconds = _nanoseconds;
    }

    /**
     * What a work says after each step.
     */
    enum Progress
    {
        /** The next step can start at once. */
        MORE,
        /** The next step waits for something, so it is tried again at the next tick. */
        WAITING,
        /** There is nothing left to do. */
        DONE
    }

    /**
     * Add a work, which starts when the ones before it are done.
     *
     * @param _work does one short step each time it is called
     */
    void add(Supplier<Progress> _work)
    {
        m_works.add(_work);
    }

    /**
     * Continue the works until the time is over. At least one step is done, so even a slow server ends them. Call it at each
     * tick.
     */
    void run()
    {
        long start = m_nanoseconds.getAsLong();
        Progress progress = Progress.MORE;
        while (progress != Progress.WAITING && !m_works.isEmpty())
        {
            progress = m_works.element().get();
            if (progress == Progress.DONE)
            {
                m_works.remove();
            }
            if (m_nanoseconds.getAsLong() - start >= m_budget)
            {
                return;
            }
        }
    }
}
