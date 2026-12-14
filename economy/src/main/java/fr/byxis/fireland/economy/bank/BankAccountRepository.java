package fr.byxis.fireland.economy.bank;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Read and write the money and the level of the banks.
 */
public class BankAccountRepository implements PlayerDataRepository<BankAccount>
{
    private static final String READ = "SELECT money, level FROM economy_bank_accounts WHERE player = ?";
    private static final String READ_MONEY = "SELECT player, money FROM economy_bank_accounts WHERE money > 0";
    private static final String WRITE = "INSERT INTO economy_bank_accounts (player, money, level) VALUES (?, ?, ?)"
            + " ON DUPLICATE KEY UPDATE money = VALUES(money), level = VALUES(level)";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public BankAccountRepository(Database _database)
    {
        this.m_database = _database;
    }

    @Override
    public BankAccount load(UUID _uuid)
    {
        return Sql.inTransaction(m_database, "Could not read the bank of " + _uuid, connection ->
                Sql.query(connection, result -> new BankAccount(result.getInt("money"), result.getInt("level")),
                        READ, _uuid.toString()).stream().findFirst().orElse(BankAccount.EMPTY));
    }

    /**
     * Read the money of every bank that has some.
     *
     * @return the money by player
     */
    public Map<UUID, Integer> loadMoney()
    {
        return Sql.inTransaction(m_database, "Could not read the money of the banks", connection ->
        {
            Map<UUID, Integer> money = new HashMap<>();
            Sql.query(connection, result -> money.put(UUID.fromString(result.getString("player")),
                    result.getInt("money")), READ_MONEY);
            return money;
        });
    }

    @Override
    public void save(UUID _uuid, BankAccount _data)
    {
        Sql.inTransaction(m_database, "Could not save the bank of " + _uuid, connection ->
                Sql.update(connection, WRITE, _uuid.toString(), _data.money(), _data.level()));
    }
}
