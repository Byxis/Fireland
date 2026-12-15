package fr.byxis.fireland.survival.thirst;

import java.time.Instant;
import org.jetbrains.annotations.Nullable;

/**
 * The thirst of one player.
 *
 * @param level             from 0, thirsty, to {@link #MAXIMUM}
 * @param nextPurification  when the next free purification is ready, or null if it is ready now
 */
public record Thirst(double level, @Nullable Instant nextPurification)
{
    /** The level of a player who is not thirsty at all. */
    public static final double MAXIMUM = 100;
    /** A new player. */
    public static final Thirst FULL = new Thirst(MAXIMUM, null);

    /**
     * Check the level and keep two decimals, the precision of the database.
     *
     * @throws IllegalArgumentException if the level is below zero or above the maximum
     */
    public Thirst
    {
        if (level < 0 || level > MAXIMUM)
        {
            throw new IllegalArgumentException("The thirst must be between 0 and 100: " + level);
        }
        level = Math.round(level * 100) / 100.0;
    }

    /**
     * Get the same thirst at another level, kept between zero and the maximum.
     *
     * @param _level the new level, which may be out of bounds
     * @return the new thirst
     */
    public Thirst withLevel(double _level)
    {
        return new Thirst(Math.clamp(_level, 0, MAXIMUM), nextPurification);
    }

    /**
     * Get the same thirst with another date of purification.
     *
     * @param _next when the next one is ready, or null if it is ready now
     * @return the new thirst
     */
    public Thirst withNextPurification(@Nullable Instant _next)
    {
        return new Thirst(level, _next);
    }
}
