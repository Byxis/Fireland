package fr.byxis.fireland.hub.player;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.hub.HubSchema;
import fr.byxis.fireland.hub.language.LanguageChoice;
import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HubPlayerRepositoryTest
{
    private static final UUID ANNA = UUID.randomUUID();

    private Database m_database;
    private HubPlayerRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        HubSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new HubPlayerRepository(m_database);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void aNewPlayerChoseNothing()
    {
        assertEquals(HubPlayer.NEW, m_repository.load(ANNA));
    }

    @Test
    void readsWhatWasWritten()
    {
        for (LanguageChoice choice : LanguageChoice.values())
        {
            HubPlayer player = HubPlayer.NEW.withLanguage(choice);

            m_repository.save(ANNA, player);

            assertEquals(player, m_repository.load(ANNA));
        }
    }

    @Test
    void readsTheRulesAndTheAge()
    {
        Instant date = Instant.parse("2027-01-01T12:30:00Z");
        HubPlayer player = HubPlayer.NEW.withSidebarHidden(true).withRules(new RulesAcceptance(3, date)).withAge(new AgeAnswer(false, date));

        m_repository.save(ANNA, player);
        assertEquals(player, m_repository.load(ANNA));

        m_repository.save(ANNA, player.withAge(null));
        assertEquals(player.withAge(null), m_repository.load(ANNA));
    }

    @Test
    void keepsAPlayerWhoChoseNothing()
    {
        m_repository.save(ANNA, HubPlayer.NEW);

        assertEquals(HubPlayer.NEW, m_repository.load(ANNA));
    }
}
