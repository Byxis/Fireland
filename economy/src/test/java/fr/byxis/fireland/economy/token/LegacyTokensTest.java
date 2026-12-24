package fr.byxis.fireland.economy.token;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.persistence.RepositoryException;
import fr.byxis.fireland.economy.EconomyDatabase;
import fr.byxis.fireland.economy.Reason;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LegacyTokensTest
{
    private static final UUID ANNA = UUID.fromString("aa6d3762-13a1-442b-9ba0-bf81ef4abeef");
    private static final UUID BEN = UUID.fromString("f5b0d344-c11b-41d9-8244-f1c575609b31");
    private static final UUID TESTER = UUID.fromString("4ae46d4c-c70f-463f-be67-bcf38101a306");

    @TempDir
    private Path m_folder;

    private Path m_file;
    private EconomyDatabase m_database;
    private TokenRepository m_repository;
    private LegacyTokens m_legacy;

    @BeforeEach
    void setUp() throws SQLException, IOException
    {
        m_database = new EconomyDatabase();
        m_repository = new TokenRepository(m_database.get(), Clock.systemUTC());
        m_legacy = new LegacyTokens(m_database.get(), Set.of(TESTER), Logger.getLogger("test"));
        m_file = m_folder.resolve("jetonsdb.yml");
        Files.writeString(m_file, ANNA + ": 54\n" + BEN + ": 0\nnobody: 3\n" + TESTER + ": 66000\n");
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    private void createHistory() throws SQLException
    {
        m_database.execute("CREATE TABLE jeton_history (number INT PRIMARY KEY, player_uuid VARCHAR(36) NOT NULL,"
                + " amount INT NOT NULL, date TIMESTAMP NOT NULL, description VARCHAR(1024) NOT NULL)");
        m_database.execute("INSERT INTO jeton_history VALUES (0, 'system', 0, '2022-11-12 00:00:00', 'init'),"
                + " (1, '" + ANNA + "', 1, '2022-11-12 17:42:49', 'Colt'),"
                + " (333, '" + ANNA + "', 324, '2025-09-08 21:35:33', 'M2')");
    }

    @Test
    void copiesTheBalancesAndTheInvoicesWithTheirNumbers() throws SQLException
    {
        createHistory();
        assertTrue(m_legacy.copy(m_file));

        assertEquals(54, m_repository.findBalance(ANNA));
        Invoice last = m_repository.findInvoices(ANNA, 0, 10).getFirst();
        assertEquals(333, last.number());
        assertEquals(-324, last.amount());
        assertNull(last.balanceAfter());
        assertEquals(Reason.LEGACY, last.reason());
        assertEquals("M2", last.detail());
        assertEquals(2, m_repository.findInvoices(ANNA, 0, 10).size());
        assertEquals(334, m_repository.apply(new TokenChange(BEN, 1, Reason.QUEST, "", null, null)).orElseThrow().number());
    }

    @Test
    void copiesOnlyOnce() throws SQLException
    {
        createHistory();
        m_legacy.copy(m_file);
        m_repository.pay(new TokenChange(ANNA, -50, Reason.SKIN, "", null, null), InvoiceState.CONFIRMED);

        assertFalse(m_legacy.copy(m_file));
        assertEquals(4, m_repository.findBalance(ANNA));
        assertEquals(3, m_repository.findInvoices(ANNA, 0, 10).size());
    }

    @Test
    void startsAgainWithZeroForTheTokensThatCameFromTests()
    {
        m_legacy.copy(m_file);
        assertEquals(0, m_repository.findBalance(TESTER));
        assertEquals(54, m_repository.findBalance(ANNA));
    }

    @Test
    void worksWithoutAnyOldInvoice()
    {
        assertFalse(m_legacy.copy(m_folder.resolve("missing.yml")));
        assertTrue(m_legacy.copy(m_file));
        assertEquals(54, m_repository.findBalance(ANNA));
    }

    @Test
    void copiesNothingWhenOnePartFails() throws SQLException
    {
        m_database.execute("CREATE TABLE jeton_history (number INT PRIMARY KEY)");

        assertThrows(RepositoryException.class, () -> m_legacy.copy(m_file));
        assertEquals(0, m_repository.findBalance(ANNA));
        m_database.execute("DROP TABLE jeton_history");
        assertTrue(m_legacy.copy(m_file));
    }

    @Test
    void refusesAnUnreadableFile() throws IOException
    {
        Files.writeString(m_file, "a: [");
        assertThrows(IllegalStateException.class, () -> m_legacy.copy(m_file));
    }
}
