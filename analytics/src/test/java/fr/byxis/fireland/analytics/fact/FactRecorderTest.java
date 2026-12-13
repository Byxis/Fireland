package fr.byxis.fireland.analytics.fact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.persistence.RepositoryException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FactRecorderTest
{
    private static final int LIMIT = 3;

    private final List<String> m_written = new ArrayList<>();
    private final List<String> m_logs = new ArrayList<>();
    private final Logger m_logger = Logger.getAnonymousLogger();
    private boolean m_databaseDown;
    private Runnable m_duringTheWrite = () ->
    {
    };
    private FactRecorder m_recorder;

    @BeforeEach
    void setUp()
    {
        m_logger.setUseParentHandlers(false);
        m_logger.addHandler(new Handler()
        {
            @Override
            public void publish(LogRecord _record)
            {
                m_logs.add(_record.getMessage());
            }

            @Override
            public void flush()
            {
            }

            @Override
            public void close()
            {
            }
        });
        m_recorder = new FactRecorder(this::write, LIMIT, m_logger);
    }

    private void write(List<Fact> _facts)
    {
        m_duringTheWrite.run();
        if (m_databaseDown)
        {
            throw new RepositoryException("down", new SQLException());
        }
        _facts.forEach(fact -> m_written.add(fact.subject()));
    }

    private void record(String... _causes)
    {
        for (String cause : _causes)
        {
            m_recorder.record(Facts.death(Facts.ANNA, cause));
        }
    }

    @Test
    void writesTheFactsInOrderAndOnlyOnce()
    {
        record("fall", "zombie");

        assertTrue(m_recorder.flush());
        assertTrue(m_recorder.flush());

        assertEquals(List.of("fall", "zombie"), m_written);
        assertEquals(0, m_recorder.pending());
    }

    @Test
    void keepsTheFactsWhenTheDatabaseDoesNotAnswer()
    {
        record("fall");
        m_databaseDown = true;

        assertFalse(m_recorder.flush());
        assertEquals(1, m_recorder.pending());

        m_databaseDown = false;
        record("zombie");
        m_recorder.flush();
        assertEquals(List.of("fall", "zombie"), m_written);
    }

    @Test
    void dropsTheOldestFactsAboveTheLimitAndTellsHowMany()
    {
        record("1", "2", "3", "4", "5");

        m_recorder.flush();

        assertEquals(List.of("3", "4", "5"), m_written);
        assertTrue(m_logs.stream().anyMatch(log -> log.contains("2 facts")), m_logs.toString());
    }

    @Test
    void keepsTheLimitWhenFactsArriveDuringAFailedWrite()
    {
        record("1", "2", "3");
        m_databaseDown = true;
        m_duringTheWrite = () -> record("4");
        m_recorder.flush();

        m_databaseDown = false;
        m_duringTheWrite = () ->
        {
        };
        m_recorder.flush();

        assertEquals(List.of("2", "3", "4"), m_written);
    }
}
