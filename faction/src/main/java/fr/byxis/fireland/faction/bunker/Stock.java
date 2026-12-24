package fr.byxis.fireland.faction.bunker;

import java.time.Duration;
import java.time.Instant;

/**
 * What a machine holds of one product. The items grow with the time, and a part of an item is never lost: an item is worth as
 * many units as the seconds that the machine needs to be full.
 *
 * @param units what the machine held at the date
 * @param since the date
 */
public record Stock(long units, Instant since)
{
    /**
     * Create the stock of a new machine.
     *
     * @param _now the date
     * @return the empty stock
     */
    public static Stock empty(Instant _now)
    {
        return new Stock(0, _now);
    }

    /**
     * Count the whole items that can be taken.
     *
     * @param _product what the machine makes
     * @param _level   the level of the bunker since the date of the stock
     * @param _now     the date
     * @return the items
     */
    public int count(Product _product, int _level, Instant _now)
    {
        return (int) (settle(_product, _level, _now).units / _product.seconds());
    }

    /**
     * Take some items.
     *
     * @param _product what the machine makes
     * @param _level   the level of the bunker since the date of the stock
     * @param _now     the date
     * @param _items   how many items are taken, at most what the machine holds
     * @return what is left
     */
    public Stock take(Product _product, int _level, Instant _now, int _items)
    {
        Stock settled = settle(_product, _level, _now);
        long left = settled.units - _items * _product.seconds();
        if (_items < 0 || left < 0)
        {
            throw new IllegalArgumentException("The machine does not hold " + _items + " " + _product.item());
        }
        return new Stock(left, settled.since);
    }

    /**
     * Write down what was made until now. Do it before a new level, so the past does not count at the new speed.
     *
     * @param _product what the machine makes
     * @param _level   the level of the bunker since the date of the stock
     * @param _now     the date
     * @return the same stock, at this date
     */
    public Stock settle(Product _product, int _level, Instant _now)
    {
        long elapsed = Math.max(0, Duration.between(since, _now).toSeconds());
        long quantity = _product.quantityAt(_level);
        long made = Math.min(quantity * _product.seconds(), units + quantity * elapsed);
        return new Stock(Math.max(units, made), since.plusSeconds(elapsed));
    }
}
