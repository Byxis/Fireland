package fr.byxis.fireland.trade.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.RepositoryException;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.trade.TradeSchema;
import java.sql.SQLException;
import java.time.Duration;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WorkbenchRepositoryTest
{
    private static final Craft AK47 = Craft.start(Recipes.ak47(), Recipes.NOW.plusNanos(123_456_789), Recipes.NOW.plusSeconds(60));
    private static final Craft BANDAGE = Craft.start(Recipes.bandage(), Recipes.NOW, Recipes.NOW.plusSeconds(30));

    private Database m_database;
    private WorkbenchRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        TradeSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new WorkbenchRepository(m_database);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void startsEmptyForANewPlayer()
    {
        assertEquals(Workbench.EMPTY, m_repository.load(Recipes.ANNA));
    }

    @Test
    void loadsExactlyWhatWasSaved()
    {
        Workbench workbench = Workbench.EMPTY.start(AK47).start(BANDAGE)
                .protect(AK47.id(), Duration.ofSeconds(10)).learn("knife").finish(BANDAGE.id()).start(BANDAGE);

        m_repository.save(Recipes.ANNA, workbench);

        assertEquals(workbench, m_repository.load(Recipes.ANNA));
    }

    @Test
    void keepsTheReadManuals()
    {
        Workbench workbench = Workbench.EMPTY.read(Manual.APPRENTICE).read(Manual.EXPERT);

        m_repository.save(Recipes.ANNA, workbench);

        assertEquals(workbench, m_repository.load(Recipes.ANNA));
    }

    @Test
    void replacesTheOldStateOfThatPlayerOnly()
    {
        Workbench boris = Workbench.EMPTY.start(BANDAGE).learn("knife");
        m_repository.save(Recipes.BORIS, boris);
        m_repository.save(Recipes.ANNA, Workbench.EMPTY.start(AK47).learn("knife"));

        Workbench after = Workbench.EMPTY.start(AK47).finish(AK47.id());
        m_repository.save(Recipes.ANNA, after);

        assertEquals(after, m_repository.load(Recipes.ANNA));
        assertEquals(boris, m_repository.load(Recipes.BORIS));
    }

    @Test
    void keepsTheOldStateWhenASaveFails()
    {
        Workbench before = Workbench.EMPTY.start(AK47).learn("knife");
        m_repository.save(Recipes.ANNA, before);
        Workbench tooLong = Workbench.EMPTY.start(BANDAGE).learn("k".repeat(101));

        assertThrows(RepositoryException.class, () -> m_repository.save(Recipes.ANNA, tooLong));

        assertEquals(before, m_repository.load(Recipes.ANNA));
    }
}
