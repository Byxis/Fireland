package fr.byxis.fireland.survival.injury;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.survival.SurvivalSchema;
import fr.byxis.fireland.survival.thirst.Thirst;
import fr.byxis.fireland.survival.thirst.ThirstRepository;
import java.sql.SQLException;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BrokenLegRepositoryTest
{
    private static final UUID ANNA = UUID.randomUUID();

    private Database m_database;
    private BrokenLegRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        SurvivalSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new BrokenLegRepository(m_database);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void aNewPlayerHasNoBrokenLeg()
    {
        assertFalse(m_repository.load(ANNA));
    }

    @Test
    void keepsABrokenLegUntilItIsHealed()
    {
        m_repository.save(ANNA, true);
        assertTrue(m_repository.load(ANNA));

        m_repository.save(ANNA, false);
        assertFalse(m_repository.load(ANNA));
    }

    @Test
    void doesNotChangeTheThirst()
    {
        ThirstRepository thirst = new ThirstRepository(m_database);

        m_repository.save(ANNA, true);
        assertEquals(Thirst.FULL, thirst.load(ANNA));

        thirst.save(ANNA, new Thirst(40, null));
        assertTrue(m_repository.load(ANNA));
    }
}
