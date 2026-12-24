package fr.byxis.fireland.nest;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;

/**
 * A clock that only moves when a test asks for it. This class contains no test.
 */
public class TestClock implements InstantSource
{
    private Instant m_now = Instant.parse("2026-12-23T12:00:00Z");

    @Override
    public Instant instant()
    {
        return m_now;
    }

    /**
     * Move the clock.
     *
     * @param _duration how much
     */
    public void advance(Duration _duration)
    {
        m_now = m_now.plus(_duration);
    }
}
