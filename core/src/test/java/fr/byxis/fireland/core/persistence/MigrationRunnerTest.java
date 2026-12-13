package fr.byxis.fireland.core.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MigrationRunnerTest
{
    private static final String MODULE = "test";
    private static final String CREATE = "001_create_notes.sql";
    private static final String ADD = "002_add_note.sql";
    private static final String BROKEN = "003_broken.sql";

    private Database m_database;
    private MigrationRunner m_runner;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        m_runner = new MigrationRunner(m_database, Logger.getLogger("test"));
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    private int count(String _table) throws SQLException
    {
        try (Connection connection = m_database.connection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM " + _table))
        {
            result.next();
            return result.getInt(1);
        }
    }

    @Test
    void runsEveryStatementOfAScript() throws SQLException
    {
        m_runner.migrate(MODULE, List.of(CREATE));

        assertEquals(2, count("notes"));
    }

    @Test
    void runsEachScriptOnlyOnce() throws SQLException
    {
        m_runner.migrate(MODULE, List.of(CREATE));
        m_runner.migrate(MODULE, List.of(CREATE, ADD));
        m_runner.migrate(MODULE, List.of(CREATE, ADD));

        assertEquals(3, count("notes"));
        assertEquals(2, count("schema_migrations"));
    }

    @Test
    void stopsAtTheScriptThatFailsAndDoesNotRememberIt() throws SQLException
    {
        assertThrows(RepositoryException.class, () -> m_runner.migrate(MODULE, List.of(CREATE, BROKEN, ADD)));

        assertEquals(2, count("notes"));
        assertEquals(1, count("schema_migrations"));
    }

    @Test
    void refusesAScriptThatDoesNotExist()
    {
        assertThrows(IllegalArgumentException.class, () -> m_runner.migrate(MODULE, List.of("004_missing.sql")));
    }
}
