package fr.byxis.fireland.common.task;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The thread that uses the database for one module, and the answers that wait for the main thread.
 */
public class DatabaseWorker implements AutoCloseable
{
    private static final int CLOSE_LIMIT_SECONDS = 30;

    private final String m_name;
    private final ExecutorService m_worker;
    private final MainThreadQueue m_answers;
    private final Background m_background;
    private final Logger m_logger;

    /**
     * Start the thread.
     *
     * @param _name   the name of the module, for the thread and the log
     * @param _logger where the failures are written
     */
    public DatabaseWorker(String _name, Logger _logger)
    {
        this.m_name = _name;
        this.m_worker = Executors.newSingleThreadExecutor(task -> new Thread(task, "fireland-" + _name));
        this.m_answers = new MainThreadQueue(_logger);
        this.m_background = new Background(m_worker, m_answers, _logger);
        this.m_logger = _logger;
    }

    /**
     * Get what runs the tasks.
     *
     * @return the runner
     */
    public Background background()
    {
        return m_background;
    }

    /**
     * Handle the answers that arrived. Call it on the main thread, at each tick.
     */
    public void runAnswers()
    {
        m_answers.runAll();
    }

    /**
     * Finish every task and its answer, then stop the thread. An answer can ask for another task, such as the delivery
     * of what was just paid, so this repeats until nothing is left. Call it on the main thread, before the database
     * closes.
     */
    @Override
    public void close()
    {
        long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(CLOSE_LIMIT_SECONDS);
        try
        {
            do
            {
                m_worker.submit(() -> true).get(limit - System.nanoTime(), TimeUnit.NANOSECONDS);
            }
            while (m_answers.runAll() > 0);
        }
        catch (TimeoutException | ExecutionException e)
        {
            m_logger.log(Level.SEVERE, m_name + " took too long to save", e);
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
        }
        m_worker.shutdown();
    }
}
