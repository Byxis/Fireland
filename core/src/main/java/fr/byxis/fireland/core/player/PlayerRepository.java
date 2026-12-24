package fr.byxis.fireland.core.player;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Read and write the players table. Every method blocks, so call them off the main thread once the server runs.
 */
public class PlayerRepository
{
    private static final String SELECT_ALL = "SELECT uuid, name FROM players"
            + " ORDER BY COALESCE(named_at, first_joined)";
    private static final String SAVE = "INSERT INTO players (uuid, name, first_joined, named_at) VALUES (?, ?, ?, ?)"
            + " ON DUPLICATE KEY UPDATE name = VALUES(name), named_at = VALUES(named_at)";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database of the plugin
     */
    public PlayerRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Load every known player.
     *
     * @return the players, from the oldest name to the newest, so the last player with a name is the current one
     */
    public List<KnownPlayer> findAll()
    {
        return Sql.inTransaction(m_database, "Could not load the known players", connection ->
                Sql.query(connection, result -> new KnownPlayer(UUID.fromString(result.getString("uuid")),
                        result.getString("name")), SELECT_ALL));
    }

    /**
     * Add a player, or update the name of a player already stored.
     *
     * @param _player the player
     * @param _seenAt when the player was seen with this name, which is also the first connection of a new player
     */
    public void save(KnownPlayer _player, Instant _seenAt)
    {
        LocalDateTime date = Sql.toStored(_seenAt);
        Sql.inTransaction(m_database, "Could not save the player " + _player.uuid(), connection ->
                Sql.update(connection, SAVE, _player.uuid().toString(), _player.name(), date, date));
    }
}
