package fr.byxis.fireland.survival.thirst;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.survival.SurvivalSchema;
import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ThirstRepositoryTest
{
    private static final UUID ANNA = UUID.randomUUID();

    private Database m_database;
    private ThirstRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        SurvivalSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new ThirstRepository(m_database);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void aNewPlayerIsNotThirsty()
    {
        assertEquals(Thirst.FULL, m_repository.load(ANNA));
    }

    @Test
    void keepsTheLevelAndTheNextPurification()
    {
        Thirst thirst = new Thirst(42.35, Instant.parse("2027-01-01T12:30:00Z"));

        m_repository.save(ANNA, thirst);
        m_repository.save(ANNA, thirst.withLevel(12.5));

        assertEquals(thirst.withLevel(12.5), m_repository.load(ANNA));
    }

    @Test
    void forgetsAPurificationThatIsReady()
    {
        m_repository.save(ANNA, new Thirst(80, Instant.parse("2027-01-01T12:30:00Z")));
        m_repository.save(ANNA, new Thirst(80, null));

        assertEquals(new Thirst(80, null), m_repository.load(ANNA));
    }
}
