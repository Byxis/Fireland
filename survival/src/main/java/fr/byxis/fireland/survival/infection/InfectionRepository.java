package fr.byxis.fireland.survival.infection;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/**
 * The infection of the players in the database.
 */
public class InfectionRepository implements PlayerDataRepository<InfectionStatus>
{
    private static final String READ = "SELECT infection, infection_end, is_minute_given, immune_until"
            + " FROM survival_players WHERE player = ?";
    private static final String WRITE = "INSERT INTO survival_players"
            + " (player, infection, infection_end, is_minute_given, immune_until) VALUES (?, ?, ?, ?, ?)"
            + " ON DUPLICATE KEY UPDATE infection = VALUES(infection), infection_end = VALUES(infection_end),"
            + " is_minute_given = VALUES(is_minute_given), immune_until = VALUES(immune_until)";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public InfectionRepository(Database _database)
    {
        this.m_database = _database;
    }

    @Override
    public InfectionStatus load(UUID _uuid)
    {
        return Sql.inTransaction(m_database, "Could not read the infection of " + _uuid, connection ->
                Sql.query(connection, InfectionRepository::read, READ, _uuid.toString())
                        .stream().findFirst().orElse(InfectionStatus.HEALTHY));
    }

    private static InfectionStatus read(ResultSet _result) throws SQLException
    {
        String kind = _result.getString("infection");
        Infection infection = kind == null ? null : new Infection(InfectionKind.valueOf(kind),
                Sql.readDate(_result, "infection_end"), _result.getBoolean("is_minute_given"));
        return new InfectionStatus(infection, Sql.readDate(_result, "immune_until"));
    }

    @Override
    public void save(UUID _uuid, InfectionStatus _data)
    {
        Infection infection = _data.current();
        Sql.inTransaction(m_database, "Could not save the infection of " + _uuid, connection ->
                Sql.update(connection, WRITE, _uuid.toString(),
                        infection == null ? null : infection.kind().name(),
                        infection == null ? null : Sql.toStored(infection.end()),
                        infection != null && infection.isMinuteGiven(),
                        Sql.toStored(_data.immuneUntil())));
    }
}
