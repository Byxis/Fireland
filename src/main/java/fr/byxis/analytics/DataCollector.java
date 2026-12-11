package fr.byxis.analytics;

import fr.byxis.db.DatabaseManager;
import fr.byxis.db.DbConnection;
import fr.byxis.fireland.Fireland;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;

public class DataCollector
{
    private static final Logger LOGGER = Logger.getLogger("Fireland");
    private static final long DAY_MILLIS = 24L * 60 * 60 * 1000;

    private final ConcurrentLinkedQueue<LogEntry> m_buffer = new ConcurrentLinkedQueue<>();
    private final Fireland m_fireland;
    private final DbConnection m_connection;

    public DataCollector(Fireland _fireland, DatabaseManager _databaseManager)
    {
        this.m_fireland = _fireland;
        this.m_connection = _databaseManager.getFirelandConnection();
        initTable();
    }

    public void initTable()
    {
        try (Connection conn = m_connection.getConnection();
                Statement stmt = conn.createStatement())
        {
            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS analytics_logs (" +
                            "id INT AUTO_INCREMENT PRIMARY KEY," +
                            "uuid VARCHAR(36) NOT NULL," +
                            "world VARCHAR(32) NOT NULL," +
                            "x DOUBLE NOT NULL," +
                            "y DOUBLE NOT NULL," +
                            "z DOUBLE NOT NULL," +
                            "type VARCHAR(50) NOT NULL," +
                            "date DATETIME NOT NULL" +
                            ")"
            );

            // Migration : les premières versions stockaient seulement le jour (DATE)
            boolean isOldDateColumn = false;
            try (ResultSet rs = stmt.executeQuery("SHOW COLUMNS FROM analytics_logs LIKE 'date'"))
            {
                if (rs.next())
                {
                    isOldDateColumn = rs.getString("Type").equalsIgnoreCase("date");
                }
            }
            if (isOldDateColumn)
            {
                stmt.executeUpdate("ALTER TABLE analytics_logs MODIFY date DATETIME NOT NULL");
                LOGGER.info("Migrated analytics_logs.date from DATE to DATETIME.");
            }
        }
        catch (SQLException e)
        {
            LOGGER.log(Level.SEVERE, "Could not create the analytics_logs table", e);
        }
    }

    /**
     * Write every buffered entry to the database.
     * Must not be called from the main thread: use {@link #flushAsync()} from the game.
     * If the insert fails, the entries are put back in the buffer for the next flush.
     */
    public synchronized void flushToDB()
    {
        if (m_buffer.isEmpty())
        {
            return;
        }

        List<LogEntry> toSave = new ArrayList<>();
        LogEntry polled;
        while ((polled = m_buffer.poll()) != null)
        {
            if (polled.getLocation() != null && polled.getLocation().getWorld() != null)
            {
                toSave.add(polled);
            }
        }
        if (toSave.isEmpty())
        {
            return;
        }

        try (Connection conn = m_connection.getConnection())
        {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO analytics_logs (uuid, world, x, y, z, type, date) VALUES (?, ?, ?, ?, ?, ?, ?)"))
            {
                for (LogEntry log : toSave)
                {
                    ps.setString(1, log.getUuid().toString());
                    ps.setString(2, log.getLocation().getWorld().getName());
                    ps.setDouble(3, log.getLocation().getX());
                    ps.setDouble(4, log.getLocation().getY());
                    ps.setDouble(5, log.getLocation().getZ());
                    ps.setString(6, log.getType().name());
                    ps.setTimestamp(7, log.getDate());
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            }
            catch (SQLException e)
            {
                conn.rollback();
                throw e;
            }
            finally
            {
                conn.setAutoCommit(true);
            }
            LOGGER.info("Flushed " + toSave.size() + " analytics entries to the database.");
        }
        catch (SQLException e)
        {
            m_buffer.addAll(toSave);
            LOGGER.log(Level.SEVERE, "Could not flush analytics data, " + toSave.size() + " entries kept for the next flush", e);
        }
    }

    public void flushAsync()
    {
        Bukkit.getScheduler().runTaskAsynchronously(m_fireland, this::flushToDB);
    }

    public void logEvent(LogEntry _entry)
    {
        m_buffer.add(_entry);
    }

    public int getBufferSize()
    {
        return m_buffer.size();
    }

    /**
     * Load the stored entries of a world, for the given types, from the last days.
     * Blocking call: run it asynchronously.
     *
     * @param _days 0 or less to load everything
     */
    public List<LogEntry> loadEntries(String _world, Set<LogType> _types, int _days)
    {
        List<LogEntry> entries = new ArrayList<>();
        if (_types.isEmpty())
        {
            return entries;
        }

        StringBuilder sql = new StringBuilder("SELECT uuid, x, y, z, type, date FROM analytics_logs WHERE world = ? AND type IN (");
        for (int i = 0; i < _types.size(); i++)
        {
            sql.append(i == 0 ? "?" : ", ?");
        }
        sql.append(')');
        if (_days > 0)
        {
            sql.append(" AND date >= ?");
        }

        try (Connection conn = m_connection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql.toString()))
        {
            int index = 1;
            ps.setString(index++, _world);
            for (LogType type : _types)
            {
                ps.setString(index++, type.name());
            }
            if (_days > 0)
            {
                ps.setTimestamp(index, new Timestamp(System.currentTimeMillis() - _days * DAY_MILLIS));
            }

            try (ResultSet rs = ps.executeQuery())
            {
                while (rs.next())
                {
                    LogType type;
                    try
                    {
                        type = LogType.valueOf(rs.getString("type"));
                    }
                    catch (IllegalArgumentException e)
                    {
                        continue;
                    }
                    Location location = new Location(Bukkit.getWorld(_world), rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"));
                    entries.add(new LogEntry(UUID.fromString(rs.getString("uuid")), location, type, rs.getTimestamp("date")));
                }
            }
        }
        catch (SQLException e)
        {
            LOGGER.log(Level.SEVERE, "Could not load analytics data", e);
        }
        return entries;
    }

    /**
     * Count the stored entries per type, from the last days.
     * Blocking call: run it asynchronously.
     *
     * @param _days 0 or less to count everything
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
                ps.setTimestamp(1, new Timestamp(System.currentTimeMillis() - _days * DAY_MILLIS));
            }
            try (ResultSet rs = ps.executeQuery())
            {
                while (rs.next())
                {
                    try
                    {
                        counts.put(LogType.valueOf(rs.getString(1)), rs.getInt(2));
                    }
                    catch (IllegalArgumentException ignored)
                    {
                        // Type removed from the enum since it was logged
                    }
                }
            }
        }
        catch (SQLException e)
        {
            LOGGER.log(Level.SEVERE, "Could not count analytics data", e);
        }
        return counts;
    }
}
