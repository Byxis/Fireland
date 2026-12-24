package fr.byxis.fireland.faction;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Read and write the factions. Every method blocks, so call it off the main thread once the server is started.
 */
public class FactionRepository
{
    private static final String READ = "SELECT id, name, color, level, money, friendly_fire, created_at FROM"
            + " faction_factions ORDER BY id";
    private static final String READ_MEMBERS = "SELECT player, faction, role, since FROM faction_members";
    private static final String READ_PERKS = "SELECT faction, perk FROM faction_unlocks";
    private static final String READ_DEPARTURES = "SELECT player, faction, name, departed_at, unread FROM"
            + " faction_departures";
    private static final String READ_LAST = "SELECT GREATEST((SELECT COALESCE(MAX(id), 0) FROM faction_factions),"
            + " (SELECT COALESCE(MAX(faction), 0) FROM faction_departures)) AS number";
    private static final String WRITE = "REPLACE INTO faction_factions (id, name, color, level, money, friendly_fire,"
            + " created_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String WRITE_MEMBER = "REPLACE INTO faction_members (player, faction, role, since)"
            + " VALUES (?, ?, ?, ?)";
    private static final String WRITE_PERK = "INSERT INTO faction_unlocks (faction, perk) VALUES (?, ?)";
    private static final String WRITE_DEPARTURE = "REPLACE INTO faction_departures (player, faction, name, departed_at,"
            + " unread) VALUES (?, ?, ?, ?, ?)";
    private static final List<String> DELETE = List.of("DELETE FROM faction_members WHERE faction = ?",
            "DELETE FROM faction_unlocks WHERE faction = ?", "DELETE FROM faction_factions WHERE id = ?");
    private static final String FACTION = "faction";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of {@link FactionSchema}
     */
    public FactionRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Read every faction.
     *
     * @return what the database holds
     */
    StoredFactions load()
    {
        return Sql.inTransaction(m_database, "Could not read the factions", connection ->
        {
            Map<Integer, Map<UUID, Member>> members = readMembers(connection);
            Map<Integer, Set<Perk>> perks = readPerks(connection);
            List<Faction> factions = Sql.query(connection, result ->
            {
                int id = result.getInt("id");
                return new Faction(id, result.getString("name"), FactionColor.valueOf(result.getString("color")),
                        result.getInt("level"), result.getInt("money"), result.getBoolean("friendly_fire"),
                        Sql.readDate(result, "created_at"), members.getOrDefault(id, Map.of()),
                        perks.getOrDefault(id, Set.of()));
            }, READ);
            List<Departure> departures = Sql.query(connection, result -> new Departure(
                    UUID.fromString(result.getString("player")), result.getInt(FACTION), result.getString("name"),
                    Sql.readDate(result, "departed_at"), result.getBoolean("unread")), READ_DEPARTURES);
            int last = Sql.query(connection, result -> result.getInt("number"), READ_LAST).getFirst();
            return new StoredFactions(factions, departures, last);
        });
    }

    /**
     * Store some changes: either all of them, or none.
     *
     * @param _changes what changed
     */
    void save(FactionChanges _changes)
    {
        Sql.inTransaction(m_database, "Could not save the factions", connection ->
        {
            for (int id : _changes.factions().keySet())
            {
                for (String delete : DELETE)
                {
                    Sql.update(connection, delete, id);
                }
            }
            for (Optional<Faction> faction : _changes.factions().values())
            {
                if (faction.isPresent())
                {
                    write(connection, faction.get());
                }
            }
            for (Departure departure : _changes.departures())
            {
                Sql.update(connection, WRITE_DEPARTURE, departure.player().toString(), departure.faction(),
                        departure.name(), Sql.toStored(departure.date()), departure.isUnread());
            }
            return null;
        });
    }

    private static void write(Connection _connection, Faction _faction) throws SQLException
    {
        Sql.update(_connection, WRITE, _faction.id(), _faction.name(), _faction.color().name(), _faction.level(),
                _faction.money(), _faction.hasFriendlyFire(), Sql.toStored(_faction.createdAt()));
        for (Map.Entry<UUID, Member> member : _faction.members().entrySet())
        {
            Sql.update(_connection, WRITE_MEMBER, member.getKey().toString(), _faction.id(),
                    member.getValue().role().name(), Sql.toStored(member.getValue().since()));
        }
        for (Perk perk : _faction.perks())
        {
            Sql.update(_connection, WRITE_PERK, _faction.id(), perk.id());
        }
    }

    private static Map<Integer, Map<UUID, Member>> readMembers(Connection _connection) throws SQLException
    {
        return Sql.query(_connection, result -> new StoredMember(result.getInt(FACTION),
                UUID.fromString(result.getString("player")),
                new Member(Role.valueOf(result.getString("role")), Sql.readDate(result, "since"))), READ_MEMBERS).stream()
                .collect(Collectors.groupingBy(StoredMember::faction,
                        Collectors.toMap(StoredMember::player, StoredMember::member)));
    }

    private static Map<Integer, Set<Perk>> readPerks(Connection _connection) throws SQLException
    {
        return Sql.query(_connection, result -> Map.entry(result.getInt(FACTION),
                Perk.find(result.getString("perk")).orElseThrow()), READ_PERKS).stream()
                .collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toSet())));
    }

    private record StoredMember(int faction, UUID player, Member member)
    {
    }
}
