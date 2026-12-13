package fr.byxis.db;

import fr.byxis.fireland.core.persistence.Database;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Give the code that is not migrated yet a connection of the core pool.
 */
public class DbConnection
{
    private final Database m_database;

    /**
     * Create the adapter.
     *
     * @param _database the database of the plugin
     */
    public DbConnection(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Borrow a connection from the pool.
     *
     * @return the connection, to close after use
     * @throws SQLException if no connection is available in time
     */
    public Connection getConnection() throws SQLException
    {
        return m_database.connection();
    }
}
