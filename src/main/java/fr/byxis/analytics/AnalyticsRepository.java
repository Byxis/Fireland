package fr.byxis.analytics;

import fr.byxis.db.DbConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Read and write the analytics events in the analytics_logs table.
 * Every method is a blocking database call: run them off the main thread, except when the server stops.
 */
public class AnalyticsRepository
{
    private static final Logger LOGGER = Logger.getLogger("Fireland");
    private static final long DAY_MILLIS = 24L * 60 * 60 * 1000;

    private static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS analytics_logs ("
            + "id INT AUTO_INCREMENT PRIMARY KEY,"
            + "uuid VARCHAR(36) NOT NULL,"
            + "world VARCHAR(32) NOT NULL,"
            + "x DOUBLE NOT NULL,"
            + "y DOUBLE NOT NULL,"
            + "z DOUBLE NOT NULL,"
            + "type VARCHAR(50) NOT NULL,"
            + "date DATETIME NOT NULL"
            + ")";
    private static final String INSERT_ENTRY =
            "INSERT INTO analytics_logs (uuid, world, x, y, z, type, date) VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final Map<String, LogType> RENAMED_TYPES = Map.of(
            "OPEN_DOMESTIQUE", LogType.OPEN_DOMESTIC,
            "OPEN_MILITAIRE", LogType.OPEN_MILITARY,
            "OPEN_ARTIFICIER", LogType.OPEN_PYROTECHNICS);

    private final DbConnection m_connection;

    /**
     * Create the repository.
     *
     * @param _connection the connection to the Fireland database
     */
    public AnalyticsRepository(DbConnection _connection)
    {
        this.m_connection = _connection;
    }

    /**
     * Create the analytics_logs table if needed and bring existing data up to date.
     * The date column moves from DATE to DATETIME, because the first versions of the table only stored the day
     * of each event. Rows stored under the former French type names get the English names.
     * Both migrations do nothing once applied, so this runs safely on every start.
     */
    public void initTable()
    {
        try (Connection conn = m_connection.getConnection();
                Statement stmt = conn.createStatement())
        {
            stmt.executeUpdate(CREATE_TABLE);
            if (hasDayOnlyDateColumn(stmt))
            {
                stmt.executeUpdate("ALTER TABLE analytics_logs MODIFY date DATETIME NOT NULL");
                LOGGER.info("Migrated analytics_logs.date from DATE to DATETIME.");
            }
            renameStoredTypes(conn);
        }
        catch (SQLException e)
        {
            LOGGER.log(Level.SEVERE, "Could not create the analytics_logs table", e);
        }
    }

    private static void renameStoredTypes(Connection _conn) throws SQLException
    {
        try (PreparedStatement ps = _conn.prepareStatement("UPDATE analytics_logs SET type = ? WHERE type = ?"))
        {
            for (Map.Entry<String, LogType> rename : RENAMED_TYPES.entrySet())
            {
                ps.setString(1, rename.getValue().name());
                ps.setString(2, rename.getKey());
                int updated = ps.executeUpdate();
                if (updated > 0 && LOGGER.isLoggable(Level.INFO))
                {
                    LOGGER.info("Renamed " + updated + " analytics_logs rows from " + rename.getKey() + " to " + rename.getValue().name() + ".");
                }
            }
        }
    }

    private static boolean hasDayOnlyDateColumn(Statement _stmt) throws SQLException
    {
        try (ResultSet rs = _stmt.executeQuery("SHOW COLUMNS FROM analytics_logs LIKE 'date'"))
        {
            return rs.next() && "date".equalsIgnoreCase(rs.getString("Type"));
        }
    }

    /**
     * Insert entries in one transaction: either all of them are stored, or none is.
     *
     * @param _entries the entries to insert, each with a location in a loaded world
     * @throws SQLException if the insert fails, after the transaction was rolled back
     */
    public void insertEntries(List<LogEntry> _entries) throws SQLException
    {
        try (Connection conn = m_connection.getConnection())
        {
            insertInTransaction(conn, _entries);
        }
    }

    private static void insertInTransaction(Connection _conn, List<LogEntry> _entries) throws SQLException
    {
        _conn.setAutoCommit(false);
        try (PreparedStatement ps = _conn.prepareStatement(INSERT_ENTRY))
        {
            for (LogEntry entry : _entries)
            {
                bindEntry(ps, entry);
                ps.addBatch();
            }
            ps.executeBatch();
            _conn.commit();
        }
        catch (SQLException e)
        {
            _conn.rollback();
            throw e;
        }
        finally
        {
            _conn.setAutoCommit(true);
        }
    }

    private static void bindEntry(PreparedStatement _ps, LogEntry _entry) throws SQLException
    {
        _ps.setString(1, _entry.getUuid().toString());
        _ps.setString(2, _entry.getWorldName());
        _ps.setDouble(3, _entry.getX());
        _ps.setDouble(4, _entry.getY());
        _ps.setDouble(5, _entry.getZ());
        _ps.setString(6, _entry.getType().name());
        _ps.setTimestamp(7, _entry.getDate());
    }

    /**
     * Load the stored entries of a world, for the given types, from the last days.
     *
     * @param _world the name of the world
     * @param _types the types to load
     * @param _days  how many days back to load, 0 or less to load everything
     * @return the matching entries, empty if none match or the query fails
     */
    public List<LogEntry> loadEntries(String _world, Set<LogType> _types, int _days)
    {
        if (_types.isEmpty())
        {
            return new ArrayList<>();
        }

        try (Connection conn = m_connection.getConnection();
                PreparedStatement ps = conn.prepareStatement(buildLoadQuery(_types.size(), _days > 0)))
        {
            bindLoadParameters(ps, _world, _types, _days);
            try (ResultSet rs = ps.executeQuery())
            {
                return readEntries(rs, Bukkit.getWorld(_world));
            }
        }
        catch (SQLException e)
        {
            LOGGER.log(Level.SEVERE, "Could not load analytics data", e);
            return new ArrayList<>();
        }
    }

    private static String buildLoadQuery(int _typeCount, boolean _isLimitedInTime)
    {
        String placeholders = String.join(", ", Collections.nCopies(_typeCount, "?"));
        String query = "SELECT uuid, x, y, z, type, date FROM analytics_logs WHERE world = ? AND type IN (" + placeholders + ")";
        return _isLimitedInTime ? query + " AND date >= ?" : query;
    }

    private static void bindLoadParameters(PreparedStatement _ps, String _world, Set<LogType> _types, int _days)
            throws SQLException
    {
        int index = 1;
        _ps.setString(index++, _world);
        for (LogType type : _types)
        {
            _ps.setString(index++, type.name());
        }
        if (_days > 0)
        {
            _ps.setTimestamp(index, since(_days));
        }
    }

    private static List<LogEntry> readEntries(ResultSet _rs, World _world) throws SQLException
    {
        List<LogEntry> entries = new ArrayList<>();
        while (_rs.next())
        {
            String uuid = _rs.getString("uuid");
            double x = _rs.getDouble("x");
            double y = _rs.getDouble("y");
            double z = _rs.getDouble("z");
            Timestamp date = _rs.getTimestamp("date");
            LogType.parse(_rs.getString("type")).ifPresent(type -> entries.add(
                    new LogEntry(UUID.fromString(uuid), new Location(_world, x, y, z), type, date)));
        }
        return entries;
    }

    /**
     * Count the stored entries per type, from the last days.
     *
     * @param _days how many days back to count, 0 or less to count everything
     * @return the number of entries per type, without the types that have none
     */
    public Map<LogType, Integer> countByType(int _days)
    {
        Map<LogType, Integer> counts = new EnumMap<>(LogType.class);
        String sql = "SELECT type, COUNT(*) FROM analytics_logs" + (_days > 0 ? " WHERE date >= ?" : "") + " GROUP BY type";

        try (Connection conn = m_connection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql))
        {
            if (_days > 0)
            {
                ps.setTimestamp(1, since(_days));
            }
            try (ResultSet rs = ps.executeQuery())
            {
                while (rs.next())
                {
                    int count = rs.getInt(2);
                    LogType.parse(rs.getString(1)).ifPresent(type -> counts.put(type, count));
                }
            }
        }
        catch (SQLException e)
        {
            LOGGER.log(Level.SEVERE, "Could not count analytics data", e);
        }
        return counts;
    }

    private static Timestamp since(int _days)
    {
        return new Timestamp(System.currentTimeMillis() - _days * DAY_MILLIS);
    }
}
