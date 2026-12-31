package fr.byxis.fireland.trade.workshop;

/**
 * What a player knows about a recipe.
 *
 * @param made    how many items they finished, including the broken ones
 * @param isKnown whether they can make it without the plan
 */
public record RecipeProgress(int made, boolean isKnown)
{
    /** The progress of a player who never made the item. */
    public static final RecipeProgress NONE = new RecipeProgress(0, false);

    /**
     * Count one more item.
     *
     * @return the new progress
     */
    public RecipeProgress countOne()
    {
        return new RecipeProgress(made + 1, isKnown);
    }

    /**
     * Learn the recipe.
     *
     * @return the new progress
     */
    public RecipeProgress learn()
    {
        return new RecipeProgress(made, true);
    }
}
