package fr.byxis.fireland.faction.bunker;

import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Read and write the bunkers. Every method blocks, so call it off the main thread once the server is started.
 */
public class BunkerRepository
{
    private static final String READ = "SELECT faction, place, level, skin, skin_changed_at FROM faction_bunkers"
            + " ORDER BY faction";
    private static final String READ_STOCKS = "SELECT faction, item, units, since FROM faction_bunker_stocks";
    private static final String READ_ITEMS = "SELECT faction, chest, slot, item FROM faction_bunker_items";
    private static final String READ_RETURNS = "SELECT player, world, x, y, z, yaw, pitch FROM faction_visits";
    private static final String WRITE = "INSERT INTO faction_bunkers (faction, place, level, skin, skin_changed_at)"
            + " VALUES (?, ?, ?, ?, ?)";
    private static final String WRITE_STOCK = "INSERT INTO faction_bunker_stocks (faction, item, units, since)"
            + " VALUES (?, ?, ?, ?)";
    private static final String WRITE_ITEM = "INSERT INTO faction_bunker_items (faction, chest, slot, item)"
            + " VALUES (?, ?, ?, ?)";
    private static final String WRITE_RETURN = "INSERT INTO faction_visits (player, world, x, y, z, yaw, pitch)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final List<String> DELETE = List.of("DELETE FROM faction_bunkers WHERE faction = ?",
            "DELETE FROM faction_bunker_stocks WHERE faction = ?");
    private static final String DELETE_ITEMS = "DELETE FROM faction_bunker_items WHERE faction = ?";
    private static final String DELETE_CHEST = DELETE_ITEMS + " AND chest = ?";
    private static final String DELETE_RETURN = "DELETE FROM faction_visits WHERE player = ?";
    private static final String FACTION = "faction";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of {@link fr.byxis.fireland.faction.FactionSchema}
     */
    public BunkerRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Read everything.
     *
     * @return what the database holds
     */
    StoredBunkers load()
    {
        return Sql.inTransaction(m_database, "Could not read the bunkers", connection ->
        {
            Map<Integer, Map<String, Stock>> stocks = new HashMap<>();
            Sql.query(connection, result -> stocks.computeIfAbsent(result.getInt(FACTION), faction -> new HashMap<>())
                    .put(result.getString("item"), new Stock(result.getLong("units"), Sql.readDate(result, "since"))),
                    READ_STOCKS);
            Map<ChestId, Map<Integer, byte[]>> chests = new HashMap<>();
            Sql.query(connection, result -> chests
                    .computeIfAbsent(new ChestId(result.getInt(FACTION), result.getInt("chest")), id -> new HashMap<>())
                    .put(result.getInt("slot"), result.getBytes("item")), READ_ITEMS);
            Map<UUID, Place> returns = new HashMap<>();
            Sql.query(connection, result -> returns.put(UUID.fromString(result.getString("player")),
                    new Place(result.getString("world"), result.getDouble("x"), result.getDouble("y"),
                            result.getDouble("z"), result.getFloat("yaw"), result.getFloat("pitch"))), READ_RETURNS);
            List<Bunker> bunkers = Sql.query(connection, result -> new Bunker(result.getInt(FACTION),
                    result.getInt("place"), result.getInt("level"), result.getString("skin"),
                    Sql.readDate(result, "skin_changed_at"), stocks.getOrDefault(result.getInt(FACTION), Map.of())), READ);
            return new StoredBunkers(bunkers, chests, returns);
        });
    }

    /**
     * Store some changes: either all of them, or none.
     *
     * @param _changes what changed
     */
    void save(BunkerChanges _changes)
    {
        Sql.inTransaction(m_database, "Could not save the bunkers", connection ->
        {
            for (int faction : _changes.bunkers().keySet())
            {
                for (String delete : DELETE)
                {
                    Sql.update(connection, delete, faction);
                }
            }
            for (Map.Entry<Integer, Optional<Bunker>> bunker : _changes.bunkers().entrySet())
            {
                if (bunker.getValue().isPresent())
                {
                    write(connection, bunker.getValue().get());
                }
                else
                {
                    Sql.update(connection, DELETE_ITEMS, bunker.getKey());
                }
            }
            for (Map.Entry<ChestId, Optional<Map<Integer, byte[]>>> chest : _changes.chests().entrySet())
            {
                writeChest(connection, chest.getKey(), chest.getValue().orElse(Map.of()));
            }
            for (Map.Entry<UUID, Optional<Place>> place : _changes.returns().entrySet())
            {
                writeReturn(connection, place.getKey(), place.getValue());
            }
            return null;
        });
    }

    private static void write(Connection _connection, Bunker _bunker) throws SQLException
    {
        Sql.update(_connection, WRITE, _bunker.faction(), _bunker.place(), _bunker.level(), _bunker.skin(),
                Sql.toStored(_bunker.skinChangedAt()));
        for (Map.Entry<String, Stock> stock : _bunker.stocks().entrySet())
        {
            Sql.update(_connection, WRITE_STOCK, _bunker.faction(), stock.getKey(), stock.getValue().units(),
                    Sql.toStored(stock.getValue().since()));
        }
    }

    private static void writeChest(Connection _connection, ChestId _chest, Map<Integer, byte[]> _items)
            throws SQLException
    {
        Sql.update(_connection, DELETE_CHEST, _chest.faction(), _chest.number());
        for (Map.Entry<Integer, byte[]> item : _items.entrySet())
        {
            Sql.update(_connection, WRITE_ITEM, _chest.faction(), _chest.number(), item.getKey(), item.getValue());
        }
    }

    private static void writeReturn(Connection _connection, UUID _player, Optional<Place> _place)
            throws SQLException
    {
        Sql.update(_connection, DELETE_RETURN, _player.toString());
        if (_place.isPresent())
        {
            Place place = _place.get();
            Sql.update(_connection, WRITE_RETURN, _player.toString(), place.world(), place.x(), place.y(), place.z(),
                    place.yaw(), place.pitch());
        }
    }
}
