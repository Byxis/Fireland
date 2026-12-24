package fr.byxis.fireland.world.ambience;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import java.util.UUID;

/**
 * Whether each player wants to hear the ambient sounds, in the database. A new player hears them.
 */
public class AmbientSoundRepository implements PlayerDataRepository<Boolean>
{
    private static final String READ = "SELECT ambient_sounds FROM world_players WHERE player = ?";
    private static final String WRITE = "INSERT INTO world_players (player, ambient_sounds) VALUES (?, ?)"
            + " ON DUPLICATE KEY UPDATE ambient_sounds = VALUES(ambient_sounds)";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public AmbientSoundRepository(Database _database)
    {
        this.m_database = _database;
    }

    @Override
    public Boolean load(UUID _uuid)
    {
        return Sql.inTransaction(m_database, "Could not read the ambient sounds of " + _uuid, connection ->
                Sql.query(connection, result -> result.getBoolean("ambient_sounds"), READ, _uuid.toString())
                        .stream().findFirst().orElse(true));
    }

    @Override
    public void save(UUID _uuid, Boolean _data)
    {
        Sql.inTransaction(m_database, "Could not save the ambient sounds of " + _uuid, connection ->
                Sql.update(connection, WRITE, _uuid.toString(), _data));
    }
}
