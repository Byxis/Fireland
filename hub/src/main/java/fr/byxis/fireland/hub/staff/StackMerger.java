package fr.byxis.fireland.hub.staff;

import java.util.ArrayList;
import java.util.List;

/**
 * Group the quantities of the same item in as few stacks as possible.
 */
final class StackMerger
{
    private StackMerger()
    {
    }

    /**
     * Fill the first stacks with the last ones. A stack that is already too big keeps its quantity.
     *
     * @param _amounts the quantity of each stack
     * @param _size    the most that a stack can hold
     * @return the new quantity of each stack, in the same order, with 0 for the empty ones
     */
    static List<Integer> merge(List<Integer> _amounts, int _size)
    {
        int left = _amounts.stream().filter(amount -> amount <= _size).mapToInt(Integer::intValue).sum();
        List<Integer> merged = new ArrayList<>();
        for (int amount : _amounts)
        {
            int next = amount > _size ? amount : Math.min(left, _size);
            left -= amount > _size ? 0 : next;
            merged.add(next);
        }
        return merged;
    }
}
