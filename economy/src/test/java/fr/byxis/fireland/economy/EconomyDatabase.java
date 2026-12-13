package fr.byxis.fireland.economy;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

/**
 * Give the tests of this module a database with its tables, which can be broken. This class contains no test.
 */
public final class EconomyDatabase implements AutoCloseable
{
    private final Database m_database;

    /**
     * Create a new database with empty tables.
     *
     * @throws SQLException if it cannot be created
     */
    public EconomyDatabase() throws SQLException
    {
        this.m_database = TestDatabase.create();
        EconomySchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
    }

    /**
     * Get the database.
     *
     * @return the connected database
     */
    public Database get()
    {
        return m_database;
    }

    /**
     * Run one statement.
     *
     * @param _sql the statement
     * @throws SQLException if it fails
     */
    public void execute(String _sql) throws SQLException
    {
        try (Connection connection = m_database.connection(); Statement statement = connection.createStatement())
        {
            statement.execute(_sql);
        }
    }

    /**
     * Break the database: every statement that uses a table fails.
     *
     * @param _table the table
     * @throws SQLException if it fails
     */
    public void hide(String _table) throws SQLException
    {
        execute("RENAME TABLE " + _table + " TO hidden");
    }

    /**
     * Repair what {@link #hide(String)} broke.
     *
     * @param _table the table
     * @throws SQLException if it fails
     */
    public void show(String _table) throws SQLException
    {
        execute("RENAME TABLE hidden TO " + _table);
    }

    @Override
    public void close()
    {
        m_database.close();
    }
}
