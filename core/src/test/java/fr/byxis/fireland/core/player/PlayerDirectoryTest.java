package fr.byxis.fireland.core.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.persistence.CoreSchema;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.persistence.TestDatabase;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.TimeZone;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlayerDirectoryTest
{
    private static final UUID FIRST = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private Instant m_now = Instant.parse("2026-12-23T12:00:00Z");
    private Database m_database;
    private PlayerRepository m_repository;
    private PlayerDirectory m_directory;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        CoreSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new PlayerRepository(m_database);
        m_directory = new PlayerDirectory(m_repository, () -> m_now = m_now.plusSeconds(1));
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

    private Optional<UUID> findAfterARestart(String _name)
    {
        return new PlayerDirectory(m_repository).findByName(_name).map(KnownPlayer::uuid);
    }

    @Test
    void givesANameToTheLastPlayerSeenWithItAfterARestart()
    {
        m_directory.register(FIRST, "Hunter");
        m_directory.register(SECOND, "Survivor");
        m_directory.register(FIRST, "Survivor");

        assertEquals(Optional.of(FIRST), findAfterARestart("Survivor"));
    }

    @Test
    void givesBackANameToAPlayerWhoTookItAgain()
    {
        m_directory.register(FIRST, "Survivor");
        m_directory.register(SECOND, "Survivor");
        m_directory.register(FIRST, "Survivor");

        assertEquals(Optional.of(FIRST), findAfterARestart("Survivor"));
    }

    @Test
    void storesTheFirstConnectionInUtcAndKeepsIt() throws SQLException
    {
        TimeZone previous = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Paris"));
        try (Connection connection = m_database.connection())
        {
            m_directory.register(FIRST, "Survivor");
            m_directory.register(FIRST, "Hunter");

            assertEquals(List.of(LocalDateTime.parse("2026-12-23T12:00:01")), Sql.query(connection,
                    result -> result.getObject(1, LocalDateTime.class), "SELECT first_joined FROM players"));
        }
        finally
        {
            TimeZone.setDefault(previous);
        }
    }
}
