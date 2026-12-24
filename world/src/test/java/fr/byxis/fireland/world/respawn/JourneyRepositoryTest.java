package fr.byxis.fireland.world.respawn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.world.WorldSchema;
import fr.byxis.fireland.world.ambience.AmbientSoundRepository;
import java.sql.SQLException;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JourneyRepositoryTest
{
    private static final UUID ANNA = UUID.randomUUID();
    private static final Journey VISITOR = new Journey("safe-zone_harbor", true);

    private Database m_database;
    private JourneyRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        WorldSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new JourneyRepository(m_database);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void aNewPlayerStartsFromNothing()
    {
        assertEquals(Journey.START, m_repository.load(ANNA));
    }

    @Test
    void keepsTheLastJourney()
    {
        m_repository.save(ANNA, Journey.START.welcome());
        assertEquals(new Journey(null, true), m_repository.load(ANNA));

        m_repository.save(ANNA, VISITOR);
        assertEquals(VISITOR, m_repository.load(ANNA));
    }

    @Test
    void theJourneyAndTheAmbientSoundsDoNotEraseEachOther()
    {
        AmbientSoundRepository sounds = new AmbientSoundRepository(m_database);

        sounds.save(ANNA, false);
        assertEquals(Journey.START, m_repository.load(ANNA));
        m_repository.save(ANNA, VISITOR);
        sounds.save(ANNA, false);

        assertFalse(sounds.load(ANNA));
        assertEquals(VISITOR, m_repository.load(ANNA));
    }
}
