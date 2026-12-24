package fr.byxis.fireland.survival.injury;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import java.util.UUID;

/**
 * Whether each player has a broken leg, in the database.
 */
public class BrokenLegRepository implements PlayerDataRepository<Boolean>
{
    private static final String READ = "SELECT is_leg_broken FROM survival_players WHERE player = ?";
    private static final String WRITE = "INSERT INTO survival_players (player, is_leg_broken) VALUES (?, ?)"
            + " ON DUPLICATE KEY UPDATE is_leg_broken = VALUES(is_leg_broken)";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public BrokenLegRepository(Database _database)
    {
        this.m_database = _database;
    }

    @Override
    public Boolean load(UUID _uuid)
    {
        return Sql.inTransaction(m_database, "Could not read the broken leg of " + _uuid, connection ->
                Sql.query(connection, result -> result.getBoolean("is_leg_broken"), READ, _uuid.toString())
                        .stream().findFirst().orElse(false));
    }

    @Override
    public void save(UUID _uuid, Boolean _data)
    {
        Sql.inTransaction(m_database, "Could not save the broken leg of " + _uuid, connection ->
                Sql.update(connection, WRITE, _uuid.toString(), _data));
    }
}
