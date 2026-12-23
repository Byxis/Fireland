package fr.byxis.fireland.common.task;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class DatabaseWorkerTest
{
    private final List<String> m_done = new ArrayList<>();

    @Test
    void finishesWhatWasPaidBeforeItStops()
    {
        DatabaseWorker worker = new DatabaseWorker("test", Logger.getLogger("test"));
        worker.background().run(() -> "paid", result ->
        {
            m_done.add(result);
            worker.background().run(() -> "delivered", m_done::add, () -> m_done.add("failed"));
        }, () -> m_done.add("failed"));
        worker.close();
        assertEquals(List.of("paid", "delivered"), m_done);
    }

    @Test
    void answersAFailureOnTheMainThread()
    {
        DatabaseWorker worker = new DatabaseWorker("test", Logger.getLogger("test"));
        worker.background().run(() ->
        {
            throw new IllegalStateException("expected by the test");
        }, () -> m_done.add("done"), () -> m_done.add("failed"));
        worker.close();
        assertEquals(List.of("failed"), m_done);
    }
}
