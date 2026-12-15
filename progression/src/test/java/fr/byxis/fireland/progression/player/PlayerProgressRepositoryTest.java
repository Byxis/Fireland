package fr.byxis.fireland.progression.player;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.progression.ProgressionSchema;
import fr.byxis.fireland.progression.level.LevelProgress;
import fr.byxis.fireland.progression.nation.Allegiance;
import fr.byxis.fireland.progression.nation.ChoiceRight;
import fr.byxis.fireland.progression.nation.Nation;
import fr.byxis.fireland.progression.quest.BlockPlace;
import fr.byxis.fireland.progression.quest.DailyQuests;
import fr.byxis.fireland.progression.quest.QuestProgress;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlayerProgressRepositoryTest
{
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);
    private static final UUID ANNA = UUID.randomUUID();
    private static final UUID BEN = UUID.randomUUID();
    private static final PlayerProgress FULL = new PlayerProgress(new LevelProgress(26, 12),
            new Allegiance(Nation.STATE, 1500, ChoiceRight.BOUGHT), Set.of(1, 2, 25),
            new DailyQuests(TODAY, List.of(
                    new QuestProgress("chests", 2, Set.of(new BlockPlace("world", -1, 2, 3),
                            new BlockPlace("essaim", 4, 5, 6)), false),
                    new QuestProgress("radio-1", 1, Set.of(), true),
                    QuestProgress.start("buying"), QuestProgress.start("selling")), false),
            new Victims(TODAY, Set.of(BEN)));

    private Database m_database;
    private PlayerProgressRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        ProgressionSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new PlayerProgressRepository(m_database);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void aNewPlayerStartsFromZero()
    {
        assertEquals(PlayerProgress.START, m_repository.load(ANNA));
    }

    @Test
    void readsWhatItWrote()
    {
        m_repository.save(ANNA, FULL);

        assertEquals(FULL, m_repository.load(ANNA));
        assertEquals(PlayerProgress.START, m_repository.load(BEN));
    }

    @Test
    void replacesWhatWasStored()
    {
        m_repository.save(ANNA, FULL);
        m_repository.save(BEN, FULL);
        m_repository.save(ANNA, PlayerProgress.START);

        assertEquals(PlayerProgress.START, m_repository.load(ANNA));
        assertEquals(FULL, m_repository.load(BEN));
    }
}
