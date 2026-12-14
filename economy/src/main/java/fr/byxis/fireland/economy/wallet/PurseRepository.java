package fr.byxis.fireland.economy.wallet;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Read and write the pocket money. Every method blocks, so call it off the main thread once the server is started.
 */
public class PurseRepository
{
    private static final String READ = "SELECT player, balance FROM economy_pocket_money";
    private static final String WRITE = "INSERT INTO economy_pocket_money (player, balance) VALUES (?, ?)"
            + " ON DUPLICATE KEY UPDATE balance = VALUES(balance)";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public PurseRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Read the money of every player.
     *
     * @return the balances
     */
    public Map<UUID, BigDecimal> load()
    {
        return Sql.inTransaction(m_database, "Could not read the pocket money", connection ->
        {
            Map<UUID, BigDecimal> balances = new HashMap<>();
            Sql.query(connection, result -> balances.put(UUID.fromString(result.getString("player")),
                    result.getBigDecimal("balance")), READ);
            return balances;
        });
    }

    /**
     * Replace the money of some players: either all of it is stored, or nothing changes.
     *
     * @param _balances the new balances
     */
    public void save(Map<UUID, BigDecimal> _balances)
    {
        Sql.inTransaction(m_database, "Could not save the pocket money", connection ->
        {
            for (Map.Entry<UUID, BigDecimal> balance : _balances.entrySet())
            {
                Sql.update(connection, WRITE, balance.getKey().toString(), balance.getValue());
            }
            return _balances.size();
        });
    }
}
