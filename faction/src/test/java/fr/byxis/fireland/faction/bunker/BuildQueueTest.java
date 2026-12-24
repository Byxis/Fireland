package fr.byxis.fireland.faction.bunker;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.faction.bunker.BuildQueue.Progress;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.junit.jupiter.api.Test;

class BuildQueueTest
{
    private static final Duration BUDGET = Duration.ofMillis(10);

    private final List<String> m_done = new ArrayList<>();
    private Duration m_time = Duration.ZERO;
    private final BuildQueue m_queue = new BuildQueue(BUDGET, () -> m_time.toNanos());

    private void add(String _name, int _stepMillis, Progress... _steps)
    {
        addAt(1, _name, _stepMillis, _steps);
    }

    private void addAt(int _place, String _name, int _stepMillis, Progress... _steps)
    {
        Iterator<Progress> steps = List.of(_steps).iterator();
        m_queue.add(_place, () ->
        {
            m_time = m_time.plusMillis(_stepMillis);
            m_done.add(_name);
            return steps.next();
        });
    }

    @Test
    void stopsWhenTheTimeOfTheTickIsOver()
    {
        add("a", 4, Progress.MORE, Progress.MORE, Progress.MORE, Progress.DONE);

        m_queue.run();
        assertEquals(List.of("a", "a", "a"), m_done);
        m_queue.run();
        assertEquals(4, m_done.size());
        m_queue.run();
        assertEquals(4, m_done.size());
    }

    @Test
    void aLongStepIsStillDone()
    {
        add("a", 50, Progress.MORE, Progress.DONE);

        m_queue.run();
        m_queue.run();

        assertEquals(List.of("a", "a"), m_done);
    }

    @Test
    void doesOneWorkAfterTheOther()
    {
        add("a", 1, Progress.MORE, Progress.WAITING, Progress.DONE);
        add("b", 1, Progress.DONE);

        m_queue.run();
        assertEquals(List.of("a", "a"), m_done);
        m_queue.run();
        assertEquals(List.of("a", "a", "a", "b"), m_done);
    }

    @Test
    void aWorkCanAddAnother()
    {
        m_queue.add(1, () ->
        {
            add("next", 1, Progress.DONE);
            return Progress.DONE;
        });

        m_queue.run();

        assertEquals(List.of("next"), m_done);
    }

    @Test
    void anotherPlaceContinuesWhileOneWaits()
    {
        addAt(1, "a", 1, Progress.WAITING, Progress.MORE, Progress.DONE);
        addAt(1, "then", 1, Progress.DONE);
        addAt(2, "b", 1, Progress.MORE, Progress.WAITING, Progress.DONE);

        m_queue.run();
        assertEquals(List.of("a", "b", "b"), m_done);
        m_queue.run();
        assertEquals(List.of("a", "b", "b", "a", "a", "then", "b"), m_done);
    }
}
