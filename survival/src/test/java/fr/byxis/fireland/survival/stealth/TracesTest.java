package fr.byxis.fireland.survival.stealth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TracesTest
{
    private static final UUID PLAYER = new UUID(0, 1);

    private Instant m_now = Instant.parse("2027-01-01T12:00:00Z");
    private final Traces m_traces = new Traces(StealthFixture.SETTINGS.traceDurations(), () -> m_now);

    private void waitFor(Duration _duration)
    {
        m_now = m_now.plus(_duration);
    }

    @Test
    void hasNoTraceAtFirst()
    {
        assertFalse(m_traces.isFresh(PLAYER, Trace.SHOT));
    }

    @Test
    void aShotLastsTenSeconds()
    {
        m_traces.leave(PLAYER, Trace.SHOT);

        waitFor(Duration.ofMillis(9_999));
        assertTrue(m_traces.isFresh(PLAYER, Trace.SHOT));
        waitFor(Duration.ofMillis(1));
        assertFalse(m_traces.isFresh(PLAYER, Trace.SHOT));
    }

    @Test
    void aSecondShotStartsTheTimeAgain()
    {
        m_traces.leave(PLAYER, Trace.SHOT);
        waitFor(Duration.ofSeconds(8));
        m_traces.leave(PLAYER, Trace.SHOT);

        waitFor(Duration.ofSeconds(8));

        assertTrue(m_traces.isFresh(PLAYER, Trace.SHOT));
    }

    @Test
    void eachActionHasItsOwnTime()
    {
        m_traces.leave(PLAYER, Trace.MOVE);
        m_traces.leave(PLAYER, Trace.MEAL);

        waitFor(Duration.ofSeconds(1));

        assertFalse(m_traces.isFresh(PLAYER, Trace.MOVE));
        assertTrue(m_traces.isFresh(PLAYER, Trace.MEAL));
    }

    @Test
    void forgetsAPlayerWhoLeaves()
    {
        m_traces.leave(PLAYER, Trace.SHOT);

        m_traces.forget(PLAYER);

        assertFalse(m_traces.isFresh(PLAYER, Trace.SHOT));
    }
}
