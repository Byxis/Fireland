package fr.byxis.fireland.faction.zone;

import fr.byxis.fireland.common.place.BlockPlace;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Location;

/**
 * A place that the factions fight for: a circle around its center.
 *
 * @param id      its name in the file and in the commands, such as {@code main-harbor}
 * @param center  the middle of the circle
 * @param arrival where the teleport arrives, or empty as long as the staff did not choose it
 * @param values  its numbers, with every {@link ZoneValue}
 */
public record Zone(String id, BlockPlace center, Optional<BlockPlace> arrival, Map<ZoneValue, Integer> values)
{
    private static final int SECONDS_PER_MINUTE = 60;

    /**
     * Create a zone.
     */
    public Zone
    {
        values = Map.copyOf(values);
    }

    /**
     * Get a number of the zone.
     *
     * @param _value which one
     * @return the number
     */
    public int value(ZoneValue _value)
    {
        return values.get(_value);
    }

    /**
     * Get the name that the players read.
     *
     * @return the name, such as {@code Main harbor}
     */
    public String name()
    {
        return id.substring(0, 1).toUpperCase(Locale.ROOT) + id.substring(1).replace('-', ' ');
    }

    /**
     * Get how long a capture alone takes.
     *
     * @return the time, in seconds
     */
    int captureSeconds()
    {
        return value(ZoneValue.CAPTURE_MINUTES) * SECONDS_PER_MINUTE;
    }

    /**
     * Get how long nobody can attack the zone after a capture.
     *
     * @return the duration
     */
    Duration protection()
    {
        return Duration.ofMinutes(value(ZoneValue.PROTECTION_MINUTES));
    }

    /**
     * Get how long a faction owns the zone at most.
     *
     * @return the duration
     */
    Duration duration()
    {
        return Duration.ofDays(value(ZoneValue.DURATION_DAYS));
    }

    /**
     * Tell whether a position is in the circle.
     *
     * @param _location the position
     * @return true in the circle, and not too far above or below its center
     */
    boolean contains(Location _location)
    {
        return center.location().filter(middle -> middle.getWorld().equals(_location.getWorld())).filter(middle ->
                Math.hypot(_location.getX() - middle.getX(), _location.getZ() - middle.getZ()) <= value(ZoneValue.RADIUS)
                        && Math.abs(_location.getY() - middle.getY()) <= value(ZoneValue.HEIGHT)).isPresent();
    }

    /**
     * Tell whether a position is around the zone.
     *
     * @param _location the position
     * @param _blocks   the distance that is accepted
     * @return true in the circle or close to it
     */
    boolean isNear(Location _location, int _blocks)
    {
        return contains(_location) || center.location()
                .filter(middle -> middle.getWorld().equals(_location.getWorld()))
                .filter(middle -> middle.distanceSquared(_location) < (double) _blocks * _blocks).isPresent();
    }

    /**
     * Change a number.
     *
     * @param _value  which one
     * @param _number the new number
     * @return the changed zone
     */
    Zone with(ZoneValue _value, int _number)
    {
        Map<ZoneValue, Integer> changed = new EnumMap<>(values);
        changed.put(_value, _number);
        return new Zone(id, center, arrival, changed);
    }

    /**
     * Change the place where the teleport arrives.
     *
     * @param _arrival the new place
     * @return the changed zone
     */
    Zone withArrival(BlockPlace _arrival)
    {
        return new Zone(id, center, Optional.of(_arrival), values);
    }
}
