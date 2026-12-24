package fr.byxis.fireland.nest.reward;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.nest.NestSchema;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CompletionRepositoryTest
{
    private static final UUID ANNA = UUID.randomUUID();
    private static final UUID BEN = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-23T12:34:56.123456Z");
    private static final Completions FULL = new Completions(Map.of("crypte", new Completion(NOW, NOW.minusSeconds(9), 3, "fireland.pet.martyr"),
            "laboratoire", new Completion(NOW, null, 1, null)));

    private Database m_database;
    private CompletionRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        NestSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new CompletionRepository(m_database);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void readsWhatItWrote()
    {
        m_repository.save(ANNA, FULL);

        assertEquals(FULL, m_repository.load(ANNA));
        assertEquals(Completions.NONE, m_repository.load(BEN));
    }

    @Test
    void replacesOnlyThePlayer()
    {
        Completions once = Completions.NONE.withSuccess("crypte", true, null, NOW);
        m_repository.save(ANNA, FULL);
        m_repository.save(BEN, FULL);
        m_repository.save(ANNA, once);

        assertEquals(once, m_repository.load(ANNA));
        assertEquals(FULL, m_repository.load(BEN));
    }
}
