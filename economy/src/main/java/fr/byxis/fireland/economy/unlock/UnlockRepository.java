package fr.byxis.fireland.economy.unlock;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.util.List;
import java.util.UUID;

/**
 * Read and write the permissions that must still be given. Every method blocks, so call it off the main thread, except when
 * the server starts.
 */
public class UnlockRepository
{
    private static final String INSERT = "INSERT INTO economy_unlocks (operation, player, permission) VALUES (?, ?, ?)";
    private static final String DELETE = "DELETE FROM economy_unlocks WHERE operation = ?";
    private static final String DELETE_UNPAID = "DELETE FROM economy_unlocks WHERE operation NOT IN"
            + " (SELECT operation FROM economy_invoices WHERE operation IS NOT NULL)";
    private static final String FIND_ALL = "SELECT * FROM economy_unlocks";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public UnlockRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Remember a permission before it is paid.
     *
     * @param _unlock the permission
     */
    public void insert(Unlock _unlock)
    {
        Sql.inTransaction(m_database, "Could not remember " + _unlock, connection ->
                Sql.update(connection, INSERT, _unlock.operation(), _unlock.player().toString(), _unlock.permission()));
    }

    /**
     * Forget a permission that was given.
     *
     * @param _unlock the permission
     */
    public void delete(Unlock _unlock)
    {
        Sql.inTransaction(m_database, "Could not forget " + _unlock, connection ->
                Sql.update(connection, DELETE, _unlock.operation()));
    }

    /**
     * Find the permissions that were paid and not given, and forget the ones that were never paid. Call it only when no
     * payment is in progress.
     *
     * @return the permissions to give
     */
    public List<Unlock> takePaid()
    {
        return Sql.inTransaction(m_database, "Could not read the permissions to give", connection ->
        {
            Sql.update(connection, DELETE_UNPAID);
            return Sql.query(connection, result -> new Unlock(result.getString("operation"),
                    UUID.fromString(result.getString("player")), result.getString("permission")), FIND_ALL);
        });
    }
}
