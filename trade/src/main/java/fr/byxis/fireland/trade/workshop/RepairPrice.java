package fr.byxis.fireland.trade.workshop;

/**
 * The price in scraps of the repair of one weapon: the more it is worn and the more scraps it costs to make, the more it costs.
 * A weapon that is completely worn costs a quarter of the scraps of its craft.
 */
public final class RepairPrice
{
    private static final int SHARE_OF_THE_CRAFT = 4;

    private RepairPrice()
    {
    }

    /**
     * Get the price of a repair, rounded up.
     *
     * @param _craftScraps the scraps that the weapon costs to make
     * @param _damage      the wear of the weapon
     * @param _maxDamage   the wear at which the weapon is completely worn
     * @return the scraps to pay, 0 for a weapon without wear
     * @throws IllegalArgumentException if the weapon cannot wear, or if a value is negative
     */
    public static int of(int _craftScraps, int _damage, int _maxDamage)
    {
        if (_craftScraps < 0 || _damage < 0 || _maxDamage < 1)
        {
            throw new IllegalArgumentException("No repair price for " + _craftScraps + " scraps and a wear of " + _damage
                    + " on " + _maxDamage);
        }
        long worn = Math.min(_damage, _maxDamage);
        return Math.toIntExact(Math.ceilDiv(_craftScraps * worn, (long) SHARE_OF_THE_CRAFT * _maxDamage));
    }
}
