package fr.byxis.db;

import fr.byxis.fireland.core.persistence.Database;

/**
 * Give the code that is not migrated yet access to the core database.
 */
public class DatabaseManager
{
    private final DbConnection m_firelandConnection;

    /**
     * Create the adapter.
     *
     * @param _database the database of the plugin
     */
    public DatabaseManager(Database _database)
    {
        this.m_firelandConnection = new DbConnection(_database);
    }

    /**
     * Get the connection to the Fireland database.
     *
     * @return the connection
     */
    public DbConnection getFirelandConnection()
    {
        return m_firelandConnection;
    }
}
