package fr.byxis.fireland.economy.task;

import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Use the database without blocking the game. The tasks run one after the other, in the order they were asked, and
 * their answers come back on the main thread in the same order.
 */
public class Background
{
    private final Executor m_worker;
    private final Executor m_mainThread;
    private final Logger m_logger;

    /**
     * Create the runner.
     *
     * @param _worker     runs the tasks, one after the other
     * @param _mainThread runs the answers on the main thread
     * @param _logger     where the failures are written
     */
    public Background(Executor _worker, Executor _mainThread, Logger _logger)
    {
        this.m_worker = _worker;
        this.m_mainThread = _mainThread;
        this.m_logger = _logger;
    }

    /**
     * Run a task that reads something.
     *
     * @param _task      the task, which must not touch the game
     * @param _answer    receives the result on the main thread
     * @param _onFailure runs on the main thread if the task fails
     * @param <T>        the type of the result
     */
    public <T> void run(Supplier<T> _task, Consumer<T> _answer, Runnable _onFailure)
    {
        m_worker.execute(() ->
        {
            T result;
            try
            {
                result = _task.get();
            }
            catch (RuntimeException e)
            {
                m_logger.log(Level.SEVERE, "The database could not be used", e);
                m_mainThread.execute(_onFailure);
                return;
            }
            m_mainThread.execute(() -> _answer.accept(result));
        });
    }

    /**
     * Run a task that writes something.
     *
     * @param _task      the task, which must not touch the game
     * @param _onSuccess runs on the main thread if the task succeeds
     * @param _onFailure runs on the main thread if the task fails
     */
    public void run(Runnable _task, Runnable _onSuccess, Runnable _onFailure)
    {
        run(() ->
        {
            _task.run();
            return true;
        }, done -> _onSuccess.run(), _onFailure);
    }
}
