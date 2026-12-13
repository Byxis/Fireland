package fr.byxis.fireland.analytics.fact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.analytics.AnalyticsSchema;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.RepositoryException;
import fr.byxis.fireland.core.persistence.TestDatabase;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FactRepositoryTest
{
    private static final Instant LAST_MONTH = Facts.NOW.minus(Duration.ofDays(30));
    private static final Optional<Instant> ALWAYS = Optional.empty();
    private static final Optional<Instant> THIS_WEEK = Optional.of(Facts.NOW.minus(Duration.ofDays(7)));
    private static final Optional<String> ANY_VERSION = Optional.empty();
    private static final String DEATH = PlayerFactType.DEATH.name();

    private Database m_database;
    private FactRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        AnalyticsSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_repository = new FactRepository(m_database);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void countsTheFactsOfEachType()
    {
        m_repository.insertAll(List.of(
                Facts.death(Facts.ANNA, "fall"),
                Facts.death(Facts.ANNA, "zombie", LAST_MONTH, "5.0"),
                Facts.purchase(Facts.ANNA, "ak47", "1500")));

        assertEquals(Map.of(DEATH, 2L, "ITEM_BOUGHT", 1L), m_repository.countByType(ALWAYS));
        assertEquals(Map.of(DEATH, 1L, "ITEM_BOUGHT", 1L), m_repository.countByType(THIS_WEEK));
    }

    @Test
    void ranksTheSubjectsWithTheirPlayersAndAmounts()
    {
        m_repository.insertAll(List.of(
                Facts.purchase(Facts.ANNA, "bandage", "20"),
                Facts.purchase(Facts.ANNA, "ak47", "1500"),
                Facts.purchase(Facts.ANNA, "ak47", "1000.50"),
                Facts.purchase(Facts.BORIS, "ak47", "1500")));

        List<SubjectRank> ranking = m_repository.rank("ITEM_BOUGHT", ALWAYS, ANY_VERSION, 10);

        assertEquals(List.of("ak47", "bandage"), ranking.stream().map(SubjectRank::subject).toList());
        SubjectRank first = ranking.getFirst();
        assertEquals(3, first.count());
        assertEquals(2, first.players());
        assertEquals(new BigDecimal("4000.50"), first.total());
        assertEquals(new BigDecimal("1333.50"), first.average());
        assertEquals(1, m_repository.rank("ITEM_BOUGHT", ALWAYS, ANY_VERSION, 1).size());
    }

    @Test
    void ranksOnlyTheChosenDaysAndVersion()
    {
        m_repository.insertAll(List.of(
                Facts.death(Facts.ANNA, "fall", Facts.NOW, "6.0"),
                Facts.death(Facts.ANNA, "zombie", Facts.NOW, "6.1"),
                Facts.death(Facts.ANNA, "lava", LAST_MONTH, "6.1")));

        assertEquals(List.of("zombie"), m_repository.rank(DEATH, THIS_WEEK, Optional.of("6.1"), 10).stream()
                .map(SubjectRank::subject).toList());
        assertEquals(2, m_repository.rank(DEATH, ALWAYS, Optional.of("6.1"), 10).size());
    }

    @Test
    void ranksAFactWithoutSubjectOrAmount()
    {
        m_repository.insertAll(List.of(Facts.death(Facts.ANNA, null)));

        SubjectRank rank = m_repository.rank(DEATH, ALWAYS, ANY_VERSION, 10).getFirst();

        assertEquals(new SubjectRank(null, 1, 1, null, null), rank);
    }

    @Test
    void findsThePositionsOfAWorld()
    {
        Fact elsewhere = new Fact(DEATH, "fall", null, Facts.ANNA, new FactPosition("world_nether", 1, 2, 3), Facts.NOW, "6.0");
        m_repository.insertAll(List.of(elsewhere, Facts.death(Facts.ANNA, "fall"), Facts.purchase(Facts.ANNA, "ak47", "1"),
                Facts.death(Facts.ANNA, "fall", LAST_MONTH, "5.0")));

        assertEquals(List.of(new FactPosition("world", 10, 64, -20)),
                m_repository.findPositions("world", Optional.of(DEATH), THIS_WEEK));
        assertEquals(3, m_repository.findPositions("world", Optional.empty(), ALWAYS).size());
    }

    @Test
    void writesAllTheFactsOrNone()
    {
        Fact worldNameTooLong = new Fact(DEATH, "fall", null, Facts.ANNA,
                new FactPosition("w".repeat(65), 0, 0, 0), Facts.NOW, "6.0");
        List<Fact> facts = List.of(Facts.death(Facts.ANNA, "fall"), worldNameTooLong);

        assertThrows(RepositoryException.class, () -> m_repository.insertAll(facts));

        assertTrue(m_repository.countByType(ALWAYS).isEmpty());
    }

    @Test
    void deletesTheFactsOlderThanTwoYearsInSmallGroups()
    {
        Instant tooOld = Facts.NOW.minus(Duration.ofDays(2 * 365 + 2));
        m_repository.insertAll(List.of(
                Facts.death(Facts.ANNA, "1", tooOld, "5.0"),
                Facts.death(Facts.ANNA, "2", tooOld, "5.0"),
                Facts.death(Facts.ANNA, "3", tooOld, "5.0"),
                Facts.death(Facts.ANNA, "recent", LAST_MONTH, "5.0")));

        int deleted = new FactRetention(m_repository, Clock.fixed(Facts.NOW, ZoneOffset.UTC), 2).deleteExpired();

        assertEquals(3, deleted);
        assertEquals(Map.of(DEATH, 1L), m_repository.countByType(ALWAYS));
    }
}
