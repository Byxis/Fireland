package fr.byxis.fireland.faction.bunker;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Does long works a few milliseconds at each tick, so the server never stops for them. The works of one place are done one
 * after the other. While one of them waits, the works of the other places continue.
 */
class BuildQueue
{
    private final long m_budget;
    private final LongSupplier m_nanoseconds;
    private final Map<Integer, Deque<Supplier<Progress>>> m_works = new LinkedHashMap<>();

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
     * Add a work, which starts when the ones before it at the same place are done.
     *
     * @param _place the number of the place
     * @param _work  does one short step each time it is called
     */
    void add(int _place, Supplier<Progress> _work)
    {
        m_works.computeIfAbsent(_place, place -> new ArrayDeque<>()).add(_work);
    }

    /**
     * Continue the works until the time is over. At least one step is done, so even a slow server ends them. Call it at each
     * tick.
     */
    void run()
    {
        long end = m_nanoseconds.getAsLong() + m_budget;
        for (Deque<Supplier<Progress>> works : List.copyOf(m_works.values()))
        {
            if (!advance(works, end))
            {
                break;
            }
        }
        m_works.values().removeIf(Deque::isEmpty);
    }

    private boolean advance(Deque<Supplier<Progress>> _works, long _end)
    {
        Progress progress = Progress.MORE;
        while (progress != Progress.WAITING && !_works.isEmpty())
        {
            progress = _works.element().get();
            if (progress == Progress.DONE)
            {
                _works.remove();
            }
            if (m_nanoseconds.getAsLong() - _end >= 0)
            {
                return false;
            }
        }
        return true;
    }
}
