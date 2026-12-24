package fr.byxis.fireland.world.stash;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.world.WorldSchema;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Map;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StashRepositoryTest
{
    private static final StashPlace FOREST = new StashPlace("world", -120, 64, 35);
    private static final StashPlace BEACH = new StashPlace("world", 800, 62, -35);
    private static final Instant BURIED = Instant.parse("2026-12-24T18:00:00Z");

    private Database m_database;
    private StashRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        WorldSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new StashRepository(m_database);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void keepsTheLastStashes()
    {
        m_repository.replaceAll(Map.of(FOREST, BURIED));
        m_repository.replaceAll(Map.of(BEACH, BURIED, new StashPlace("newmap", 800, 62, -35), BURIED.plusSeconds(60)));

        assertEquals(Map.of(BEACH, BURIED, new StashPlace("newmap", 800, 62, -35), BURIED.plusSeconds(60)), m_repository.findAll());
    }

    @Test
    void canBeEmpty()
    {
        m_repository.replaceAll(Map.of(FOREST, BURIED));
        m_repository.replaceAll(Map.of());

        assertEquals(Map.of(), m_repository.findAll());
    }
}
