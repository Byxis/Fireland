package fr.byxis.fireland.world;

import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.world.respawn.Arrival;
import fr.byxis.fireland.world.respawn.Side;
import java.time.Duration;
import java.util.Map;
import java.util.Set;

/**
 * The places that the tests share: one zone for each side, in a small world. This class contains no test.
 */
public final class TestPlaces
{
    /** The name of the world. */
    public static final String WORLD = "world";
    /** A zone open to everybody. */
    public static final String HARBOR = "safe-zone_harbor";
    /** A zone of the State. */
    public static final String FORT = "safe-zone_fort";
    /** A zone of the Outcasts. */
    public static final String CAMP = "safe-zone_camp";
    /** Where the players come back to life in each zone. */
    public static final Map<String, Arrival> ARRIVALS = Map.of(HARBOR, new Arrival(Side.NEUTRAL, at(10)),
            FORT, new Arrival(Side.STATE, at(20)), CAMP, new Arrival(Side.OUTCASTS, at(30)));
    /** The base of each side. */
    public static final Map<Side, Place> BASES = Map.of(Side.STATE, at(-20), Side.OUTCASTS, at(-30), Side.NEUTRAL, at(-10));
    /** Everything together. */
    public static final SafeZoneSettings SETTINGS = new SafeZoneSettings(Set.of(WORLD), Duration.ofSeconds(30), ARRIVALS,
            BASES, new Place("tutorial", 0.5, -51, -0.5, 0, 0));

    private TestPlaces()
    {
    }

    /**
     * Create a place on a line.
     *
     * @param _x the position on this line
     * @return the place
     */
    public static Place at(double _x)
    {
        return new Place(WORLD, _x, 64, 0, 0, 0);
    }
}
