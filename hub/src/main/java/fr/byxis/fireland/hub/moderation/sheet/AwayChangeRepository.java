package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Reads and writes the changes that wait for the players. Every method blocks, so call it off the main thread once the server
 * is started.
 */
public class AwayChangeRepository
{
    private static final String READ = "SELECT player, slot, item_before, item_after FROM hub_away_items";
    private static final String CLEAR = "DELETE FROM hub_away_items";
    private static final String WRITE = "INSERT INTO hub_away_items (player, slot, item_before, item_after)"
            + " VALUES (?, ?, ?, ?)";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public AwayChangeRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Read every change.
     *
     * @return the changes
     */
    List<StoredChange> load()
    {
        return Sql.inTransaction(m_database, "Could not read the items that wait for the players", connection ->
                Sql.query(connection, result -> new StoredChange(UUID.fromString(result.getString("player")),
                        result.getInt("slot"), result.getBytes("item_before"), result.getBytes("item_after")), READ));
    }

    /**
     * Replace every change.
     *
     * @param _changes what to store
     */
    void save(Collection<StoredChange> _changes)
    {
        Sql.inTransaction(m_database, "Could not save the items that wait for the players", connection ->
        {
            Sql.update(connection, CLEAR);
            Sql.updateAll(connection, WRITE, _changes, change -> new Object[] {change.player().toString(), change.slot(),
                    change.before(), change.after()});
            return null;
        });
    }
}
