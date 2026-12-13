package fr.byxis.fireland.items.loot;

import java.util.List;

/**
 * The result of a conversion by {@link LootConverter}.
 *
 * @param converted how many items were replaced
 * @param tables    how many tables contained them
 * @param unknown   the names that match no item, or several ones, in alphabetical order
 */
public record LootConversion(int converted, int tables, List<String> unknown)
{
}
