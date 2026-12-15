package fr.byxis.fireland.survival.thirst;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * The thirst of the players in the database.
 */
public class ThirstRepository implements PlayerDataRepository<Thirst>
{
    private static final String READ = "SELECT thirst, next_purification FROM survival_players WHERE player = ?";
    private static final String WRITE = "INSERT INTO survival_players (player, thirst, next_purification) VALUES (?, ?, ?)"
            + " ON DUPLICATE KEY UPDATE thirst = VALUES(thirst), next_purification = VALUES(next_purification)";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public ThirstRepository(Database _database)
    {
        this.m_database = _database;
    }

    @Override
    public Thirst load(UUID _uuid)
    {
        return Sql.inTransaction(m_database, "Could not read the thirst of " + _uuid, connection ->
                Sql.query(connection, result -> new Thirst(result.getBigDecimal("thirst").doubleValue(),
                        Sql.readDate(result, "next_purification")), READ, _uuid.toString())
                        .stream().findFirst().orElse(Thirst.FULL));
    }

    @Override
    public void save(UUID _uuid, Thirst _data)
    {
        Sql.inTransaction(m_database, "Could not save the thirst of " + _uuid, connection ->
                Sql.update(connection, WRITE, _uuid.toString(), BigDecimal.valueOf(_data.level()),
                        Sql.toStored(_data.nextPurification())));
    }
}
