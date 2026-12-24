package fr.byxis.fireland.hub.welcome;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * The windows that wait for a click. The connection of a player waits here, while the click arrives from another thread.
 */
public class PendingAnswers
{
    private final Map<UUID, Question> m_questions = new ConcurrentHashMap<>();

    /**
     * Show a window and wait for its answer.
     *
     * @param _player the player
     * @param _window the window
     * @param _show   shows the window
     * @param _limit  how long to wait
     * @return the answer, or nothing if the player left or took too long
     */
    public Optional<WelcomeAnswer> await(UUID _player, WelcomeWindow _window, Runnable _show, Duration _limit)
    {
        Question question = new Question(_window, new CompletableFuture<>());
        m_questions.put(_player, question);
        try
        {
            _show.run();
            return question.answer().completeOnTimeout(Optional.empty(), _limit.toMillis(), TimeUnit.MILLISECONDS).join();
        }
        finally
        {
            m_questions.remove(_player, question);
        }
    }

    /**
     * Receive a click. A click that does not belong to the window that waits, such as a second one, is ignored.
     *
     * @param _player the player
     * @param _answer the button
     */
    public void receive(UUID _player, WelcomeAnswer _answer)
    {
        Question question = m_questions.get(_player);
        if (question != null && question.window().answers().contains(_answer))
        {
            question.answer().complete(Optional.of(_answer));
        }
    }

    /**
     * Stop waiting for a player who left.
     *
     * @param _player the player
     */
    public void cancel(UUID _player)
    {
        Question question = m_questions.get(_player);
        if (question != null)
        {
            question.answer().complete(Optional.empty());
        }
    }

    /**
     * Stop waiting for everyone, so nothing holds the server when it stops.
     */
    public void cancelAll()
    {
        m_questions.keySet().forEach(this::cancel);
    }

    private record Question(WelcomeWindow window, CompletableFuture<Optional<WelcomeAnswer>> answer)
    {
    }
}
