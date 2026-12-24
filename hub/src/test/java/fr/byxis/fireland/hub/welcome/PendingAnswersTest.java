package fr.byxis.fireland.hub.welcome;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(10)
class PendingAnswersTest
{
    private static final UUID ANNA = UUID.randomUUID();
    private static final UUID BEN = UUID.randomUUID();
    private static final Duration LONG = Duration.ofMinutes(5);

    private final PendingAnswers m_answers = new PendingAnswers();

    private Optional<WelcomeAnswer> await(Runnable _show, Duration _limit)
    {
        return m_answers.await(ANNA, WelcomeWindow.RULES, _show, _limit);
    }

    @Test
    void givesTheAnswerFromAnotherThread()
    {
        assertEquals(Optional.of(WelcomeAnswer.ACCEPT),
                await(() -> Thread.startVirtualThread(() -> m_answers.receive(ANNA, WelcomeAnswer.ACCEPT)), LONG));
    }

    @Test
    void ignoresAClickOfAnotherWindowOrOfAnotherPlayer()
    {
        assertEquals(Optional.of(WelcomeAnswer.REFUSE), await(() ->
        {
            m_answers.receive(ANNA, WelcomeAnswer.OLD_ENOUGH);
            m_answers.receive(BEN, WelcomeAnswer.ACCEPT);
            m_answers.receive(ANNA, WelcomeAnswer.REFUSE);
            m_answers.receive(ANNA, WelcomeAnswer.ACCEPT);
        }, LONG));
    }

    @Test
    void forgetsAWindowThatIsAnswered()
    {
        await(() -> m_answers.receive(ANNA, WelcomeAnswer.ACCEPT), LONG);

        m_answers.receive(ANNA, WelcomeAnswer.ACCEPT);

        assertEquals(Optional.empty(), await(() -> m_answers.cancel(ANNA), LONG));
    }

    @Test
    void stopsWaitingAfterTheLimit()
    {
        assertEquals(Optional.empty(), await(() -> m_answers.cancel(BEN), Duration.ofMillis(10)));
        assertEquals(Optional.empty(), await(() -> m_answers.cancel(BEN), Duration.ofSeconds(-1)));
    }

    @Test
    void stopsWaitingWhenTheServerStops()
    {
        assertEquals(Optional.empty(), await(m_answers::cancelAll, LONG));
    }
}
