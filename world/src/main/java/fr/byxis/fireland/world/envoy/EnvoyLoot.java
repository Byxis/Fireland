package fr.byxis.fireland.world.envoy;

import fr.byxis.fireland.world.stash.Find;
import java.util.List;

/**
 * What one kind of drop holds and gives.
 *
 * @param commands   what the console runs for the first player who opens, where {@code %player%} is their name
 * @param lots       how many lots are drawn
 * @param finds      the lots
 * @param rareChance the chances out of 100 that one rare lot is added
 * @param rare       the rare lots
 */
public record EnvoyLoot(List<String> commands, int lots, List<Find> finds, int rareChance, List<Find> rare)
{
    /**
     * Copy the collections.
     */
    public EnvoyLoot
    {
        commands = List.copyOf(commands);
        finds = List.copyOf(finds);
        rare = List.copyOf(rare);
    }
}
