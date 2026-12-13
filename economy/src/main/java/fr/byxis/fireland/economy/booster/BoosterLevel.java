package fr.byxis.fireland.economy.booster;

import java.util.List;

/**
 * What a booster brings to every player.
 *
 * @param number the level, from 1 to {@link #MAXIMUM}
 */
public record BoosterLevel(int number)
{
    /** The number of the best level. */
    public static final int MAXIMUM = 3;
    /** Every level, the weakest first. */
    public static final List<BoosterLevel> ALL = List.of(new BoosterLevel(1), new BoosterLevel(2),
            new BoosterLevel(MAXIMUM));

    private static final int TOKENS_PER_HOUR = 100;
    private static final int EXPERIENCE_PERCENT = 25;
    private static final int KILL_PERCENT = 5;

    /**
     * Check the level.
     */
    public BoosterLevel
    {
        if (number < 1 || number > MAXIMUM)
        {
            throw new IllegalArgumentException("Unknown level of booster: " + number);
        }
    }

    /**
     * Get the price.
     *
     * @param _hours how long the booster lasts
     * @return the price in tokens
     */
    public int price(int _hours)
    {
        return TOKENS_PER_HOUR * number * _hours;
    }

    /**
     * Get the experience that is added.
     *
     * @return the bonus, in percent
     */
    public int experiencePercent()
    {
        return EXPERIENCE_PERCENT * number;
    }

    /**
     * Get the most money that a creature can give.
     *
     * @return the money
     */
    public int maximumCreatureMoney()
    {
        return number;
    }

    /**
     * Get what the server adds to the money taken from a killed player.
     *
     * @return the bonus, in percent
     */
    public int killPercent()
    {
        return KILL_PERCENT * number;
    }
}
