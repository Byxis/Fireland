package fr.byxis.fireland.progression.quest;

import fr.byxis.fireland.common.place.BlockPlace;
import org.bukkit.Material;

/**
 * Something that a player did, and that a quest can count.
 */
public sealed interface QuestAction
{
    /**
     * A creature died.
     *
     * @param type its name in MythicMobs
     */
    record Kill(String type) implements QuestAction
    {
    }

    /**
     * A block was opened or touched.
     *
     * @param material its kind
     * @param place    where it is
     */
    record UseBlock(Material material, BlockPlace place) implements QuestAction
    {
    }

    /**
     * The player entered a region.
     *
     * @param region its name in WorldGuard
     */
    record EnterRegion(String region) implements QuestAction
    {
    }

    /**
     * Items were made, without counting the ones that broke.
     *
     * @param amount how many
     */
    record Craft(int amount) implements QuestAction
    {
    }

    /**
     * Something was bought.
     *
     * @param money what the player paid
     */
    record Buy(int money) implements QuestAction
    {
    }

    /**
     * Something was sold.
     *
     * @param money what the player received
     */
    record Sell(int money) implements QuestAction
    {
    }
}
