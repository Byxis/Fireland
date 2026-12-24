package fr.byxis.fireland.survival.infection;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.survival.SurvivalSchema;
import fr.byxis.fireland.survival.thirst.Thirst;
import fr.byxis.fireland.survival.thirst.ThirstRepository;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InfectionRepositoryTest
{
    private static final UUID ANNA = UUID.randomUUID();
    private static final Instant NOON = Instant.parse("2027-01-01T12:00:00Z");

    private Database m_database;
    private InfectionRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        SurvivalSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new InfectionRepository(m_database);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void theTablesCanBeUpdatedAgainAfterACrash() throws SQLException
    {
        InfectionStatus status = new InfectionStatus(new Infection(InfectionKind.PRIMARY, NOON, false), null);
        m_repository.save(ANNA, status);
        try (Connection connection = m_database.connection(); Statement statement = connection.createStatement())
        {
            statement.execute("DELETE FROM schema_migrations");
        }

        SurvivalSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));

        assertEquals(status, m_repository.load(ANNA));
    }

    @Test
    void aNewPlayerIsHealthy()
    {
        assertEquals(InfectionStatus.HEALTHY, m_repository.load(ANNA));
    }

    @Test
    void keepsTheInfectionAndTheImmunity()
    {
        InfectionStatus status = new InfectionStatus(new Infection(InfectionKind.MYCELIAL, NOON, true), NOON.plusSeconds(60));

        m_repository.save(ANNA, status);

        assertEquals(status, m_repository.load(ANNA));
    }

    @Test
    void forgetsAHealedInfection()
    {
        m_repository.save(ANNA, new InfectionStatus(new Infection(InfectionKind.PRIMARY, NOON, false), null));
        m_repository.save(ANNA, InfectionStatus.HEALTHY);

        assertEquals(InfectionStatus.HEALTHY, m_repository.load(ANNA));
    }

    @Test
    void sharesTheRowOfThePlayerWithTheThirst()
    {
        ThirstRepository thirst = new ThirstRepository(m_database);
        InfectionStatus status = new InfectionStatus(new Infection(InfectionKind.BRUTAL, NOON, false), null);

        m_repository.save(ANNA, status);
        assertEquals(Thirst.FULL, thirst.load(ANNA));
        thirst.save(ANNA, new Thirst(40, null));

        assertEquals(status, m_repository.load(ANNA));
        assertEquals(new Thirst(40, null), thirst.load(ANNA));
    }
}
