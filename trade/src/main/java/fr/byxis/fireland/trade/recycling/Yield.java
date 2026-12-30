package fr.byxis.fireland.trade.recycling;

import java.util.random.RandomGenerator;
import java.util.stream.IntStream;

/**
 * How much of one material an item gives when it is recycled.
 *
 * @param material the identifier of the material
 * @param minimum  the lowest number for one item
 * @param maximum  the highest number for one item
 */
public record Yield(String material, int minimum, int maximum)
{
    /**
     * Create a yield.
     *
     * @throws IllegalArgumentException if the minimum is negative or above the maximum, or if it never gives anything
     */
    public Yield
    {
        if (minimum < 0 || maximum < minimum || maximum == 0)
        {
            throw new IllegalArgumentException("Recycling cannot give from " + minimum + " to " + maximum + " " + material);
        }
    }

    /**
     * Draw how much a stack gives. Each item of the stack has its own draw.
     *
     * @param _items  how many items are recycled
     * @param _random the source of the draws
     * @return the number of units of the material, which can be zero
     * @throws IllegalArgumentException if there is no item
     */
    public int draw(int _items, RandomGenerator _random)
    {
        if (_items < 1)
        {
            throw new IllegalArgumentException("Cannot recycle " + _items + " items");
        }
        return IntStream.range(0, _items).map(item -> _random.nextInt(minimum, maximum + 1)).sum();
    }
}
