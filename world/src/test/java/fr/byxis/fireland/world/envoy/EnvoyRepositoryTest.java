package fr.byxis.fireland.world.envoy;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.world.WorldSchema;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EnvoyRepositoryTest
{
    private static final SavedDrop DROP = new SavedDrop(new BlockPlace("world", -4, 70, 12), EnvoyKind.SATURDAY,
            EnvoyLook.CONTAINER,            Instant.parse("2027-01-02T19:15:00Z"), true, new byte[] {1, 2, 3});

    private Database m_database;
    private EnvoyRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        WorldSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new EnvoyRepository(m_database);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void keepsTheDrop()
    {
        m_repository.replace(Optional.of(DROP));

        SavedDrop found = m_repository.find().orElseThrow();

        assertEquals(DROP.place(), found.place());
        assertEquals(DROP.kind(), found.kind());
        assertEquals(DROP.look(), found.look());
        assertEquals(DROP.endsAt(), found.endsAt());
        assertEquals(DROP.isClaimed(), found.isClaimed());
        assertArrayEquals(DROP.content(), found.content());
    }

    @Test
    void forgetsTheDrop()
    {
        m_repository.replace(Optional.of(DROP));
        m_repository.replace(Optional.empty());

        assertEquals(Optional.empty(), m_repository.find());
    }
}
