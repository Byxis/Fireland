package fr.byxis.fireland.hub.restart;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;

/**
 * A clock that a test moves by hand. This class contains no test.
 */
class MovableClock implements InstantSource
{
    private Instant m_now = Instant.parse("2027-01-01T12:00:00Z");

    @Override
    public Instant instant()
    {
        return m_now;
    }

    void advance(Duration _duration)
    {
        m_now = m_now.plus(_duration);
    }
}
