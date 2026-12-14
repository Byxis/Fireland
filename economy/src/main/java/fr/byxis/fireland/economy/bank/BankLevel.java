package fr.byxis.fireland.economy.bank;

import java.util.List;
import java.util.Optional;

/**
 * What a bank offers at one level.
 *
 * @param number       the level, from 0
 * @param maximumMoney the money it can hold
 * @param slots        the items it can hold, without the bonus of a rank
 */
public record BankLevel(int number, int maximumMoney, int slots)
{
    /** The number of the best level. */
    public static final int MAXIMUM = 6;

    private static final List<BankLevel> LEVELS = List.of(
            new BankLevel(0, 1000, 9),
            new BankLevel(1, 2500, 18),
            new BankLevel(2, 5000, 27),
            new BankLevel(3, 10_000, 36),
            new BankLevel(4, 25_000, 45),
            new BankLevel(5, 50_000, 54),
            new BankLevel(MAXIMUM, 100_000, 54));

    /**
     * Get a level.
     *
     * @param _number the level, from 0 to {@link #MAXIMUM}
     * @return what it offers
     */
    public static BankLevel of(int _number)
    {
        return LEVELS.get(_number);
    }

    /**
     * Get the next level.
     *
     * @return the next level, or empty at the best one
     */
    public Optional<BankLevel> next()
    {
        return number == MAXIMUM ? Optional.empty() : Optional.of(of(number + 1));
    }

    /**
     * Get the price of the next level.
     *
     * @return the price, which is the money that this level can hold
     */
    public int upgradePrice()
    {
        return maximumMoney;
    }
}
