package fr.byxis.fireland.trade.workshop;

import java.util.random.RandomGenerator;

/**
 * Draws whether an item breaks when its player takes it.
 */
public class BreakRisk
{
    private static final int WHOLE = 100;

    private final int m_percentage;
    private final RandomGenerator m_random;

    /**
     * Create the risk.
     *
     * @param _percentage how many items out of 100 break
     * @param _random     the source of the draws
     * @throws IllegalArgumentException if the percentage is not between 0 and 100
     */
    public BreakRisk(int _percentage, RandomGenerator _random)
    {
        if (_percentage < 0 || _percentage > WHOLE)
        {
            throw new IllegalArgumentException("A risk of " + _percentage + " % is not possible");
        }
        this.m_percentage = _percentage;
        this.m_random = _random;
    }

    /**
     * Draw for one item.
     *
     * @param _craft the item
     * @return whether it breaks, which never happens to a protected one
     */
    public boolean breaks(Craft _craft)
    {
        return !_craft.isProtected() && m_random.nextInt(WHOLE) < m_percentage;
    }
}
