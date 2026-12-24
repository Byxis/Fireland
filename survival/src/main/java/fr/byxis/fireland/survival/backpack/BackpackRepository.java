package fr.byxis.fireland.survival.backpack;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.util.Optional;
import java.util.UUID;

/**
 * Read and write the content of the backpacks. Every method blocks, so call it off the main thread.
 */
class BackpackRepository
{
    private static final String READ = "SELECT holder, content FROM survival_backpacks WHERE number = ?";
    private static final String WRITE = "INSERT INTO survival_backpacks (number, holder, content) VALUES (?, ?, ?)"
            + " ON DUPLICATE KEY UPDATE holder = VALUES(holder), content = VALUES(content)";

    private final Database m_database;

    BackpackRepository(Database _database)
    {
        this.m_database = _database;
    }

    Optional<StoredBackpack> load(UUID _number)
    {
        return Sql.inTransaction(m_database, "Could not read the backpack " + _number, connection ->
                Sql.query(connection, result -> new StoredBackpack(UUID.fromString(result.getString("holder")),
                        result.getBytes("content")), READ, _number.toString()).stream().findFirst());
    }

    void save(UUID _number, StoredBackpack _backpack)
    {
        Sql.inTransaction(m_database, "Could not save the backpack " + _number, connection ->
                Sql.update(connection, WRITE, _number.toString(), _backpack.holder().toString(), _backpack.items()));
    }
}
