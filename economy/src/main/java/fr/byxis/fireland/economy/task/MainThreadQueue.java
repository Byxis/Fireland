package fr.byxis.fireland.economy.task;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The answers of the database, which wait for the main thread. Unlike a task of the scheduler, an answer can still be
 * handled while the plugin stops, so nothing that was paid is forgotten.
 */
public class MainThreadQueue implements Executor
{
    private final Queue<Runnable> m_tasks = new ConcurrentLinkedQueue<>();
    private final Logger m_logger;

    /**
     * Create an empty queue.
     *
     * @param _logger where the failures are written
     */
    public MainThreadQueue(Logger _logger)
    {
        this.m_logger = _logger;
    }

    @Override
    public void execute(Runnable _task)
    {
        m_tasks.add(_task);
    }

    /**
     * Run every task that waits. Call it on the main thread, at each tick. A task that fails does not stop the others.
     *
     * @return how many tasks ran
     */
    public int runAll()
    {
        int count = 0;
        for (Runnable task = m_tasks.poll(); task != null; task = m_tasks.poll())
        {
            try
            {
                task.run();
            }
            catch (RuntimeException e)
            {
                m_logger.log(Level.SEVERE, "An answer of the database could not be handled", e);
            }
            count++;
        }
        return count;
    }
}
