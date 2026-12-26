package fr.byxis.fireland.hub.map;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Queue;
import org.junit.jupiter.api.Test;

class PaceTest
{
    private final Queue<Runnable> m_nextTick = new ArrayDeque<>();
    private long m_now;
    private int m_steps;

    private void step()
    {
        m_steps++;
        m_now += 40;
    }

    private void startWork(Pace _pace)
    {
        _pace.execute(() ->
        {
            step();
            if (m_steps < 5)
            {
                startWork(_pace);
            }
        });
    }

    @Test
    void theStepsFillTheTimeOfATick()
    {
        startWork(new Pace(m_nextTick::add, Duration.ofNanos(100), () -> m_now));
        assertEquals(0, m_steps);

        m_nextTick.remove().run();
        assertEquals(3, m_steps);
        m_nextTick.remove().run();

        assertEquals(5, m_steps);
    }

    @Test
    void withoutTimeThereIsOneStepInEachTick()
    {
        startWork(new Pace(m_nextTick::add, Duration.ZERO, () -> m_now));

        for (int tick = 1; tick <= 5; tick++)
        {
            m_nextTick.remove().run();
            assertEquals(tick, m_steps);
        }
        assertEquals(0, m_nextTick.size());
    }

    @Test
    void severalWorksShareTheSameTicks()
    {
        Pace pace = new Pace(m_nextTick::add, Duration.ZERO, () -> m_now);
        pace.execute(this::step);
        pace.execute(this::step);

        assertEquals(1, m_nextTick.size());
        m_nextTick.remove().run();
        assertEquals(1, m_steps);
        m_nextTick.remove().run();

        assertEquals(2, m_steps);
        assertEquals(0, m_nextTick.size());
    }
}
