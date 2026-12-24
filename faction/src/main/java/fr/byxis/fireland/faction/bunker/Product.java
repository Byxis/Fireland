package fr.byxis.fireland.faction.bunker;

import java.time.Duration;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/**
 * An item that a bunker produces.
 *
 * @param item       its identifier in the catalog of the items
 * @param machine    the machine that makes it
 * @param days       how long the machine needs to be full
 * @param quantities how many items fill the machine, from each level of the bunker
 */
public record Product(String item, Machine machine, int days, NavigableMap<Integer, Integer> quantities)
{
    /**
     * Copy the quantities.
     */
    public Product
    {
        quantities = new TreeMap<>(quantities);
    }

    /**
     * Get how many items fill the machine.
     *
     * @param _level the level of the bunker
     * @return the items, or 0 if this level does not make them yet
     */
    public int quantityAt(int _level)
    {
        Map.Entry<Integer, Integer> quantity = quantities.floorEntry(_level);
        return quantity == null ? 0 : quantity.getValue();
    }

    /**
     * Get how long the machine needs to be full.
     *
     * @return the seconds
     */
    long seconds()
    {
        return Duration.ofDays(days).toSeconds();
    }
}
