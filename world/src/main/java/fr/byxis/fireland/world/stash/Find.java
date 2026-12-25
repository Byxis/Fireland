package fr.byxis.fireland.world.stash;

import java.util.Map;

/**
 * Something that a stash can hide.
 *
 * @param name   its name in the file, which the statistics keep
 * @param chance the chance to find it, out of 100
 * @param items  the amount of each item, by its identifier
 */
public record Find(String name, int chance, Map<String, Integer> items)
{
    /**
     * Copy the items.
     */
    public Find
    {
        items = Map.copyOf(items);
    }
}
