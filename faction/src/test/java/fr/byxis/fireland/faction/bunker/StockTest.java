package fr.byxis.fireland.faction.bunker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StockTest
{
    private static final Instant START = Instant.parse("2026-12-23T12:00:00Z");
    private static final Product STEAK = new Product("steak", Machine.KITCHEN, 1, new TreeMap<>(Map.of(2, 32, 3, 64)));

    private static Instant after(long _hours)
    {
        return START.plus(Duration.ofHours(_hours));
    }

    @ParameterizedTest
    @CsvSource({"2, 0, 0", "2, 12, 16", "2, 24, 32", "2, 240, 32", "3, 12, 32", "3, 24, 64", "1, 240, 0", "2, -5, 0"})
    void theMachineFillsWithTheTime(int _level, int _hours, int _items)
    {
        assertEquals(_items, Stock.empty(START).count(STEAK, _level, after(_hours)));
    }

    @Test
    void anUpgradeDoesNotDoubleThePast()
    {
        Stock stock = Stock.empty(START).settle(STEAK, 2, after(12));

        assertEquals(16, stock.count(STEAK, 3, after(12)));
        assertEquals(48, stock.count(STEAK, 3, after(24)));
    }

    @Test
    void aPartOfAnItemIsNotLost()
    {
        Stock stock = Stock.empty(START);
        for (int minute = 1; minute <= 24 * 60; minute++)
        {
            Instant now = START.plus(Duration.ofMinutes(minute));
            stock = stock.take(STEAK, 2, now, stock.count(STEAK, 2, now));
        }

        assertEquals(0, stock.units());
    }

    @Test
    void whatIsNotTakenStays()
    {
        Stock stock = Stock.empty(START).take(STEAK, 2, after(24), 30);

        assertEquals(2, stock.count(STEAK, 2, after(24)));
    }

    @Test
    void nobodyTakesMoreThanTheMachineHolds()
    {
        Stock stock = Stock.empty(START);

        assertThrows(IllegalArgumentException.class, () -> stock.take(STEAK, 2, after(12), 17));
        assertThrows(IllegalArgumentException.class, () -> stock.take(STEAK, 2, after(12), -1));
    }
}
