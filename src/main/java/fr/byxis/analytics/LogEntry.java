package fr.byxis.analytics;

import java.sql.Timestamp;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * One analytics event: who triggered it, where, what kind of event it was and when.
 * Instances are immutable.
 */
public final class LogEntry
{
    private final UUID m_uuid;
    private final Location m_location;
    private final LogType m_type;
    private final Timestamp m_date;

    /**
     * Create an entry from stored or already known values.
     *
     * @param _uuid     the player who triggered the event
     * @param _location where the event happened
     * @param _type     the kind of event
     * @param _date     when the event happened
     */
    public LogEntry(UUID _uuid, Location _location, LogType _type, Timestamp _date)
    {
        this.m_uuid = _uuid;
        this.m_location = _location;
        this.m_type = _type;
        this.m_date = _date;
    }

    /**
     * Create an entry for an event a player triggers now, at their current location.
     *
     * @param _player the player who triggered the event
     * @param _type   the kind of event
     * @return the new entry, dated now
     */
    public static LogEntry forPlayer(Player _player, LogType _type)
    {
        return new LogEntry(_player.getUniqueId(), _player.getLocation(), _type, new Timestamp(System.currentTimeMillis()));
    }

    /**
     * Tell whether the entry can be written to the database, which needs a location in a loaded world.
     *
     * @return true if the entry has a location and a world
     */
    public boolean isStorable()
    {
        return m_location != null && m_location.getWorld() != null;
    }

    /**
     * Get the player who triggered the event.
     *
     * @return the player's UUID
     */
    public UUID getUuid()
    {
        return m_uuid;
    }

    /**
     * Get the name of the world the event happened in.
     *
     * @return the world name, or null if the world is not loaded
     */
    public String getWorldName()
    {
        World world = m_location.getWorld();
        return world == null ? null : world.getName();
    }

    /**
     * Get the X coordinate of the event.
     *
     * @return the exact X coordinate
     */
    public double getX()
    {
        return m_location.getX();
    }

    /**
     * Get the Y coordinate of the event.
     *
     * @return the exact Y coordinate
     */
    public double getY()
    {
        return m_location.getY();
    }

    /**
     * Get the Z coordinate of the event.
     *
     * @return the exact Z coordinate
     */
    public double getZ()
    {
        return m_location.getZ();
    }

    /**
     * Get the X coordinate of the block the event happened in.
     *
     * @return the block X coordinate
     */
    public int getBlockX()
    {
        return m_location.getBlockX();
    }

    /**
     * Get the Z coordinate of the block the event happened in.
     *
     * @return the block Z coordinate
     */
    public int getBlockZ()
    {
        return m_location.getBlockZ();
    }

    /**
     * Get the kind of event.
     *
     * @return the event type
     */
    public LogType getType()
    {
        return m_type;
    }

    /**
     * Get when the event happened.
     *
     * @return the event date and time
     */
    public Timestamp getDate()
    {
        return m_date;
    }

    @Override
    public String toString()
    {
        return "LogEntry{m_uuid=" + m_uuid
                + ", m_location=" + m_location
                + ", m_type=" + m_type
                + ", m_date=" + m_date
                + '}';
    }
}
