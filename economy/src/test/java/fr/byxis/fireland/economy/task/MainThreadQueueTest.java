package fr.byxis.fireland.economy.task;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class MainThreadQueueTest
{
    private final MainThreadQueue m_queue = new MainThreadQueue(Logger.getLogger("test"));
    private final List<String> m_done = new ArrayList<>();

    @Test
    void runsTheTasksInOrderEvenAfterAFailure()
    {
        m_queue.execute(() -> m_done.add("first"));
        m_queue.execute(() ->
        {
            throw new IllegalStateException("expected by the test");
        });
        m_queue.execute(() -> m_queue.execute(() -> m_done.add("added later")));
        assertEquals(List.of(), m_done);

        m_queue.runAll();
        m_queue.runAll();
        assertEquals(List.of("first", "added later"), m_done);
    }
}
