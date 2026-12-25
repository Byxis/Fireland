package fr.byxis.fireland.world.note;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.world.WorldSchema;
import java.sql.SQLException;
import java.util.Map;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NoteRepositoryTest
{
    private static final NotePlace PLACE = new NotePlace("world", -120, 64, 35);
    private static final Note NOTE = new Note("Ne buvez pas l'eau du puits.\nElle est noire. ☣", "Do not drink from the well.",
            "well-1");

    private Database m_database;
    private NoteRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        WorldSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new NoteRepository(m_database);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void keepsTheTextOfEachPlace()
    {
        NotePlace sameBlockElsewhere = new NotePlace("tutorial", PLACE.x(), PLACE.y(), PLACE.z());

        m_repository.save(PLACE, NOTE);
        m_repository.save(sameBlockElsewhere, new Note("Bienvenue", "", ""));

        assertEquals(Map.of(PLACE, NOTE, sameBlockElsewhere, new Note("Bienvenue", "", "")), m_repository.findAll());
    }

    @Test
    void aNewTextReplacesTheOldOne()
    {
        m_repository.save(PLACE, new Note("Brouillon", "", "draft"));
        m_repository.save(PLACE, NOTE);

        assertEquals(Map.of(PLACE, NOTE), m_repository.findAll());
    }

    @Test
    void anEmptyNoteIsDeleted()
    {
        m_repository.save(PLACE, NOTE);
        m_repository.save(PLACE, Note.EMPTY);

        assertEquals(Map.of(), m_repository.findAll());
    }
}
