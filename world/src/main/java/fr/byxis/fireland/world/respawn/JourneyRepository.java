package fr.byxis.fireland.world.respawn;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import java.util.UUID;

/**
 * The journey of each player, in the database.
 */
public class JourneyRepository implements PlayerDataRepository<Journey>
{
    private static final String READ = "SELECT last_safe_zone, is_welcomed FROM world_players WHERE player = ?";
    private static final String WRITE = "INSERT INTO world_players (player, last_safe_zone, is_welcomed) VALUES (?, ?, ?)"
            + " ON DUPLICATE KEY UPDATE last_safe_zone = VALUES(last_safe_zone), is_welcomed = VALUES(is_welcomed)";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public JourneyRepository(Database _database)
    {
        this.m_database = _database;
    }

    @Override
    public Journey load(UUID _uuid)
    {
        return Sql.inTransaction(m_database, "Could not read the journey of " + _uuid, connection ->
                Sql.query(connection, result -> new Journey(result.getString("last_safe_zone"),
                        result.getBoolean("is_welcomed")), READ, _uuid.toString())
                        .stream().findFirst().orElse(Journey.START));
    }

    @Override
    public void save(UUID _uuid, Journey _data)
    {
        Sql.inTransaction(m_database, "Could not save the journey of " + _uuid, connection ->
                Sql.update(connection, WRITE, _uuid.toString(), _data.lastSafeZone(), _data.isWelcomed()));
    }
}
