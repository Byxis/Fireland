package fr.byxis.fireland.faction.zone;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Read and write who holds the zones. Every method blocks, so call it off the main thread once the server is started.
 */
public class ZoneRepository
{
    private static final String READ = "SELECT zone, faction, captured_at, paid_on FROM faction_zone_owners";
    private static final String READ_PARTICIPANTS = "SELECT zone, player FROM faction_zone_participants";
    private static final String READ_TIMES = "SELECT zone, faction, seconds FROM faction_zone_times";
    private static final String WRITE = "INSERT INTO faction_zone_owners (zone, faction, captured_at, paid_on)"
            + " VALUES (?, ?, ?, ?)";
    private static final String WRITE_PARTICIPANT = "INSERT INTO faction_zone_participants (zone, player) VALUES (?, ?)";
    private static final String WRITE_TIME = "INSERT INTO faction_zone_times (zone, faction, seconds) VALUES (?, ?, ?)";
    private static final List<String> CLEAR = List.of("DELETE FROM faction_zone_owners",
            "DELETE FROM faction_zone_participants", "DELETE FROM faction_zone_times");
    private static final String ZONE = "zone";
    private static final String FACTION = "faction";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of the faction module
     */
    public ZoneRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Read everything.
     *
     * @return what the database holds
     */
    HeldZones load()
    {
        return Sql.inTransaction(m_database, "Could not read the zones", connection ->
        {
            Map<String, Set<UUID>> participants = Sql.query(connection, result -> Map.entry(result.getString(ZONE),
                    UUID.fromString(result.getString("player"))), READ_PARTICIPANTS).stream()
                    .collect(Collectors.groupingBy(Map.Entry::getKey,
                            Collectors.mapping(Map.Entry::getValue, Collectors.toSet())));
            Map<String, Ownership> owners = Sql.query(connection, result -> Map.entry(result.getString(ZONE),
                    new Ownership(result.getInt(FACTION), Sql.readDate(result, "captured_at"),
                            result.getObject("paid_on", LocalDate.class),
                            participants.getOrDefault(result.getString(ZONE), Set.of()))), READ).stream()
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            Map<HeldZones.Holding, Long> seconds = Sql.query(connection, result -> Map.entry(
                    new HeldZones.Holding(result.getString(ZONE), result.getInt(FACTION)), result.getLong("seconds")),
                    READ_TIMES).stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            return new HeldZones(owners, seconds);
        });
    }

    /**
     * Replace everything. There are few zones, so nothing is gained by looking for what changed.
     *
     * @param _zones what to store
     */
    void save(HeldZones _zones)
    {
        Sql.inTransaction(m_database, "Could not save the zones", connection ->
        {
            for (String clear : CLEAR)
            {
                Sql.update(connection, clear);
            }
            for (Map.Entry<String, Ownership> owner : _zones.owners().entrySet())
            {
                write(connection, owner.getKey(), owner.getValue());
            }
            for (Map.Entry<HeldZones.Holding, Long> time : _zones.seconds().entrySet())
            {
                Sql.update(connection, WRITE_TIME, time.getKey().zone(), time.getKey().faction(), time.getValue());
            }
            return null;
        });
    }

    private static void write(Connection _connection, String _zone, Ownership _owner) throws SQLException
    {
        Sql.update(_connection, WRITE, _zone, _owner.faction(), Sql.toStored(_owner.since()), _owner.paidOn());
        for (UUID player : _owner.participants())
        {
            Sql.update(_connection, WRITE_PARTICIPANT, _zone, player.toString());
        }
    }
}
