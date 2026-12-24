package fr.byxis.fireland.world.ambience;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.world.WorldSchema;
import java.sql.SQLException;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AmbientSoundRepositoryTest
{
    private static final UUID ANNA = UUID.randomUUID();

    private Database m_database;
    private AmbientSoundRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        WorldSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new AmbientSoundRepository(m_database);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void aNewPlayerHearsTheSounds()
    {
        assertTrue(m_repository.load(ANNA));
    }

    @Test
    void keepsTheLastChoice()
    {
        m_repository.save(ANNA, false);
        assertFalse(m_repository.load(ANNA));

        m_repository.save(ANNA, true);
        assertTrue(m_repository.load(ANNA));
    }
}
