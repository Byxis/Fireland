package fr.byxis.fireland.faction.zone;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * The numbers that the staff can choose for each zone.
 */
public enum ZoneValue
{
    /** The size of the circle, in blocks. */
    RADIUS(1),
    /** How far above and below the center a player still counts, in blocks. */
    HEIGHT(1),
    /** How long a capture alone takes. */
    CAPTURE_MINUTES(1),
    /** When a captured zone can be attacked again. */
    PROTECTION_MINUTES(0),
    /** When an owned zone becomes free again. */
    DURATION_DAYS(1),
    /** What the treasury gets each midnight. */
    DAILY_MONEY(0),
    /** What the treasury gets at the end of the duration. */
    FINAL_MONEY(0),
    /** What each participant gets at the end of the duration. */
    FINAL_TOKENS(0),
    /** What a player pays for the teleport. */
    TRAVEL_PRICE(0);

    /** The largest number of every value. */
    static final int MAXIMUM = 1_000_000;

    private final int m_minimum;

    ZoneValue(int _minimum)
    {
        this.m_minimum = _minimum;
    }

    /**
     * Get the name used in the file and in the command.
     *
     * @return the name, such as {@code daily-money}
     */
    public String id()
    {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /**
     * Get the smallest number that is accepted.
     *
     * @return the number
     */
    public int minimum()
    {
        return m_minimum;
    }

    /**
     * Find a value from its name.
     *
     * @param _id the name
     * @return the value, or empty if there is none
     */
    public static Optional<ZoneValue> find(String _id)
    {
        return Arrays.stream(values()).filter(value -> value.id().equals(_id)).findFirst();
    }
}
