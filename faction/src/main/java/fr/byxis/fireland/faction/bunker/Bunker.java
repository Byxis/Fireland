package fr.byxis.fireland.faction.bunker;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * The bunker of a faction. It never changes: each change gives a new object.
 *
 * @param faction       the number of the faction
 * @param place         its place in the world of the bunkers, from 1
 * @param level         its level, from 1
 * @param skin          its look
 * @param skinChangedAt when the look was chosen, or null if it never was
 * @param stocks        what the machines hold, by the identifier of the item
 */
public record Bunker(int faction, int place, int level, String skin, @Nullable Instant skinChangedAt,
        Map<String, Stock> stocks)
{
    /**
     * Copy the stocks.
     */
    public Bunker
    {
        stocks = Map.copyOf(stocks);
    }

    /**
     * Go to another level. What the machines made until now does not change.
     *
     * @param _level the new level
     * @param _rules what the machines make
     * @param _now   the date
     * @return the bunker with this level
     */
    public Bunker withLevel(int _level, BunkerRules _rules, Instant _now)
    {
        Map<String, Stock> settled = new HashMap<>(stocks);
        _rules.products().forEach(product ->
                settled.computeIfPresent(product.item(), (item, stock) -> stock.settle(product, level, _now)));
        return new Bunker(faction, place, _level, skin, skinChangedAt, settled);
    }

    /**
     * Change the look.
     *
     * @param _skin the new look
     * @param _now  the date
     * @return the bunker with this look
     */
    public Bunker withSkin(String _skin, Instant _now)
    {
        return new Bunker(faction, place, level, _skin, _now, stocks);
    }

    /**
     * Change what a machine holds.
     *
     * @param _item  the identifier of the item
     * @param _stock what the machine holds now
     * @return the bunker with this stock
     */
    public Bunker withStock(String _item, Stock _stock)
    {
        Map<String, Stock> changed = new HashMap<>(stocks);
        changed.put(_item, _stock);
        return new Bunker(faction, place, level, skin, skinChangedAt, changed);
    }

    /**
     * Start the machines that the bunker does not know yet, such as the ones added to the file.
     *
     * @param _rules what the machines make
     * @param _now   the date
     * @return the bunker with every machine
     */
    public Bunker withEveryStock(BunkerRules _rules, Instant _now)
    {
        Map<String, Stock> completed = new HashMap<>(stocks);
        _rules.products().forEach(product -> completed.putIfAbsent(product.item(), Stock.empty(_now)));
        return new Bunker(faction, place, level, skin, skinChangedAt, completed);
    }
}
