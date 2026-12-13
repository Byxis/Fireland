package fr.byxis.fireland.core.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.TestDatabase;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlayerDirectoryTest
{
    private static final UUID FIRST = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private Database m_database;
    private PlayerRepository m_repository;
    private PlayerDirectory m_directory;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        try (Connection connection = m_database.connection(); Statement statement = connection.createStatement())
        {
            statement.execute("CREATE TABLE players ("
                    + "uuid VARCHAR(36) PRIMARY KEY, name VARCHAR(16) NOT NULL, first_joined TIMESTAMP NOT NULL)");
        }
        m_repository = new PlayerRepository(m_database);
        m_directory = new PlayerDirectory(m_repository);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void findsAPlayerByNameInAnyCase()
    {
        m_directory.register(FIRST, "Survivor");

        assertEquals(Optional.of(new KnownPlayer(FIRST, "Survivor")), m_directory.findByName("sURVIVOR"));
        assertEquals("Survivor", m_directory.find(FIRST).orElseThrow().name());
        assertTrue(m_directory.findByName("Nobody").isEmpty());
    }

    @Test
    void keepsThePlayersAfterARestart()
    {
        m_directory.register(FIRST, "Survivor");

        assertEquals(FIRST, new PlayerDirectory(m_repository).findByName("Survivor").orElseThrow().uuid());
    }

    @Test
    void forgetsTheOldNameOfAPlayer()
    {
        m_directory.register(FIRST, "Survivor");
        m_directory.register(FIRST, "Hunter");

        assertTrue(m_directory.findByName("Survivor").isEmpty());
        assertEquals(FIRST, m_directory.findByName("Hunter").orElseThrow().uuid());
        assertEquals(List.of(new KnownPlayer(FIRST, "Hunter")), m_repository.findAll());
    }

    @Test
    void givesANameToTheLastPlayerSeenWithIt()
    {
        m_directory.register(FIRST, "Survivor");
        m_directory.register(SECOND, "Survivor");
        m_directory.register(FIRST, "Hunter");

        assertEquals(SECOND, m_directory.findByName("Survivor").orElseThrow().uuid());
        assertEquals(2, m_directory.all().size());
    }
}
