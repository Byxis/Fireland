package fr.byxis.fireland.loot;

import com.codisimus.plugins.phatloots.PhatLoot;
import java.util.List;

/**
 * The result of a conversion by {@link LootConverter}.
 *
 * @param converted how many items were replaced
 * @param changed   the loots that contain them, to save
 * @param unknown   the names that match no item, or several ones, in alphabetical order
 */
public record LootConversion(int converted, List<PhatLoot> changed, List<String> unknown)
{
}
