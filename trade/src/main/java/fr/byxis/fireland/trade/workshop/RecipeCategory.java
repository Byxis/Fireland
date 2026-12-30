package fr.byxis.fireland.trade.workshop;

import java.time.Duration;

/**
 * What the recipes of the same difficulty have in common.
 *
 * @param name         the letter shown to the players
 * @param itemsToLearn how many items a player makes before they can learn the recipe for ever
 * @param duration     the time to make an item, unless the recipe has its own
 * @param experience   the points received when the recipe is learned
 */
public record RecipeCategory(String name, int itemsToLearn, Duration duration, int experience)
{
    /**
     * Create a category.
     *
     * @throws IllegalArgumentException if a value is out of range
     */
    public RecipeCategory
    {
        if (itemsToLearn < 1 || duration.isNegative() || experience < 0)
        {
            throw new IllegalArgumentException("The category " + name + " has a value out of range");
        }
    }
}
