package fr.byxis.fireland.core.player;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.RepositoryException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Read and write the players table. Every method blocks, so call them off the main thread once the server runs.
 */
public class PlayerRepository
{
    private static final String SELECT_ALL = "SELECT uuid, name FROM players ORDER BY first_joined";
    private static final String SAVE = "INSERT INTO players (uuid, name, first_joined) VALUES (?, ?, ?)"
            + " ON DUPLICATE KEY UPDATE name = VALUES(name)";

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
     * @return the players, from the first who joined to the last
     */
    public List<KnownPlayer> findAll()
    {
        try (Connection connection = m_database.connection();
                PreparedStatement statement = connection.prepareStatement(SELECT_ALL);
                ResultSet result = statement.executeQuery())
        {
            List<KnownPlayer> players = new ArrayList<>();
            while (result.next())
            {
                players.add(new KnownPlayer(UUID.fromString(result.getString("uuid")), result.getString("name")));
            }
            return players;
        }
        catch (SQLException e)
        {
            throw new RepositoryException("Could not load the known players", e);
        }
    }

    /**
     * Add a player, or update the name of a player already stored.
     *
     * @param _player   the player
     * @param _joinedAt the date to keep as first connection if the player is new
     */
    public void save(KnownPlayer _player, Instant _joinedAt)
    {
        try (Connection connection = m_database.connection();
                PreparedStatement statement = connection.prepareStatement(SAVE))
        {
            statement.setString(1, _player.uuid().toString());
            statement.setString(2, _player.name());
            statement.setTimestamp(3, Timestamp.from(_joinedAt));
            statement.executeUpdate();
        }
        catch (SQLException e)
        {
            throw new RepositoryException("Could not save the player " + _player.uuid(), e);
        }
    }
}
