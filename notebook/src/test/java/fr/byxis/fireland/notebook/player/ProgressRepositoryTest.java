package fr.byxis.fireland.notebook.player;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.notebook.NotebookSchema;
import java.sql.SQLException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProgressRepositoryTest
{
    private static final UUID ANNA = UUID.randomUUID();
    private static final UUID BEN = UUID.randomUUID();
    private static final Progress FULL = new Progress(Map.of("Infecte", 126, "Hurleur", 1),
            Set.of(new Fact(Fact.Kind.REGION, "centrale"), new Fact(Fact.Kind.NOTE, "plant-1"),
                    new Fact(Fact.Kind.NEST, "centrale"))).withNews(Set.of("infected", "plant"));

    private Database m_database;
    private ProgressRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        NotebookSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new ProgressRepository(m_database);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void aNewPlayerHasAnEmptyNotebook()
    {
        assertEquals(Progress.START, m_repository.load(ANNA));
    }

    @Test
    void readsWhatItWroteForEachPlayer()
    {
        m_repository.save(ANNA, FULL);

        assertEquals(FULL, m_repository.load(ANNA));
        assertEquals(Progress.START, m_repository.load(BEN));
    }

    @Test
    void goesBackToAnOlderNotebook()
    {
        m_repository.save(ANNA, FULL);
        m_repository.save(BEN, FULL);
        m_repository.save(ANNA, Progress.START);

        assertEquals(Progress.START, m_repository.load(ANNA));
        assertEquals(FULL, m_repository.load(BEN));
    }
}
