package fr.byxis.fireland.economy.bank;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.economy.persistence.Sql;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Read and write the items of the banks. Every method blocks, so call it off the main thread.
 */
public class BankItemRepository
{
    private static final String READ = "SELECT slot, item FROM economy_bank_items WHERE player = ?";
    private static final String DELETE = "DELETE FROM economy_bank_items WHERE player = ? AND slot >= ? AND slot < ?";
    private static final String INSERT = "INSERT INTO economy_bank_items (player, slot, item) VALUES (?, ?, ?)";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public BankItemRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Read every item of a bank.
     *
     * @param _owner the player
     * @return the items by slot
     */
    public Map<Integer, byte[]> load(UUID _owner)
    {
        return Sql.inTransaction(m_database, "Could not read the items in the bank of " + _owner, connection ->
        {
            Map<Integer, byte[]> items = new TreeMap<>();
            Sql.query(connection, result -> items.put(result.getInt("slot"), result.getBytes("item")), READ,
                    _owner.toString());
            return items;
        });
    }

    /**
     * Replace the items of one chest: either all of them are stored, or nothing changes.
     *
     * @param _owner the player
     * @param _chest the number of the chest, from 0
     * @param _items the items by slot, counted from the first chest
     */
    public void save(UUID _owner, int _chest, Map<Integer, byte[]> _items)
    {
        int first = _chest * BankChest.SIZE;
        Sql.inTransaction(m_database, "Could not save the items in the bank of " + _owner, connection ->
        {
            Sql.update(connection, DELETE, _owner.toString(), first, first + BankChest.SIZE);
            for (Map.Entry<Integer, byte[]> item : _items.entrySet())
            {
                Sql.update(connection, INSERT, _owner.toString(), item.getKey(), item.getValue());
            }
            return _items.size();
        });
    }
}
