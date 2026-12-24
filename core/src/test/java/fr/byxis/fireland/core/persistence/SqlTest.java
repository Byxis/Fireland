package fr.byxis.fireland.core.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SqlTest
{
    private static final String INSERT = "INSERT INTO things (name, created_at) VALUES (?, ?)";
    private static final String FAILURE = "Could not do it";

    private Database m_database;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        Sql.inTransaction(m_database, FAILURE, connection -> Sql.update(connection,
                "CREATE TABLE things (id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(10), created_at DATETIME)"));
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    private <T> List<T> read(Sql.RowReader<T> _reader)
    {
        return Sql.inTransaction(m_database, FAILURE,
                connection -> Sql.query(connection, _reader, "SELECT name, created_at FROM things ORDER BY id"));
    }

    @Test
    void numbersTheNewRows()
    {
        List<Long> numbers = Sql.inTransaction(m_database, FAILURE, connection ->
                List.of(Sql.insert(connection, INSERT, "a", null), Sql.insert(connection, INSERT, "b", null)));

        assertEquals(List.of(1L, 2L), numbers);
        assertEquals(List.of("a", "b"), read(row -> row.getString("name")));
    }

    @Test
    void keepsNothingWhenOneChangeFails()
    {
        assertThrows(RepositoryException.class, () -> Sql.inTransaction(m_database, FAILURE, connection ->
        {
            Sql.insert(connection, INSERT, "a", null);
            return Sql.insert(connection, INSERT, "much too long for this column", null);
        }));

        assertEquals(List.of(), read(row -> row.getString("name")));
    }

    private void insertAll(String... _names)
    {
        Sql.inTransaction(m_database, FAILURE, connection ->
        {
            Sql.updateAll(connection, INSERT, List.of(_names), name -> new Object[] {name, null});
            return _names.length;
        });
    }

    @Test
    void changesManyRowsTogether()
    {
        insertAll();
        insertAll("a", "b", "c");

        assertEquals(List.of("a", "b", "c"), read(row -> row.getString("name")));
    }

    @Test
    void keepsNoneOfTheRowsWhenOneFails()
    {
        assertThrows(RepositoryException.class, () -> insertAll("a", "much too long for this column", "c"));

        assertEquals(List.of(), read(row -> row.getString("name")));
    }

    @Test
    void storesTheDatesInUtc()
    {
        Instant date = Instant.parse("2026-12-13T21:30:00Z");
        Sql.inTransaction(m_database, FAILURE,
                connection -> Sql.insert(connection, INSERT, "a", Sql.toStored(date)));

        assertEquals(List.of(date), read(row -> Sql.readDate(row, "created_at")));
        assertEquals(List.of("2026-12-13 21:30:00"), read(row -> row.getString("created_at").substring(0, 19)));
        assertNull(Sql.toStored(null));
    }
}
