package fr.byxis.fireland.trade.workshop;

import java.time.Duration;
import java.util.Map;

/**
 * How to make one item in the workshop.
 *
 * @param item      the identifier of the item, which is also the one of the recipe
 * @param plan      the identifier of the plan that a player holds to make it before knowing it
 * @param category  its difficulty
 * @param materials how many of each material it costs, by identifier
 * @param duration  the time to make it
 */
public record Recipe(String item, String plan, RecipeCategory category, Map<String, Integer> materials, Duration duration)
{
    private static final int WHOLE = 100;

    /**
     * Create a recipe.
     *
     * @throws IllegalArgumentException if it costs nothing, or if its duration is negative
     */
    public Recipe
    {
        materials = Map.copyOf(materials);
        if (materials.isEmpty() || materials.values().stream().anyMatch(amount -> amount < 1))
        {
            throw new IllegalArgumentException("The recipe " + item + " must cost at least one of each material");
        }
        if (duration.isNegative())
        {
            throw new IllegalArgumentException("The recipe " + item + " has a negative duration");
        }
    }

    /**
     * Check that a player has enough of every material.
     *
     * @param _owned how many of each material the player has
     * @return whether the recipe can start
     */
    public boolean isPaidBy(Map<String, Integer> _owned)
    {
        return materials.entrySet().stream()
                .allMatch(material -> _owned.getOrDefault(material.getKey(), 0) >= material.getValue());
    }

    /**
     * Get the time to make the item for a player who works faster.
     *
     * @param _bonus the percentage of time saved
     * @return the shorter time
     * @throws IllegalArgumentException if the bonus is not between 0 and 100
     */
    public Duration durationWithBonus(int _bonus)
    {
        if (_bonus < 0 || _bonus > WHOLE)
        {
            throw new IllegalArgumentException("A bonus of " + _bonus + " % is not possible");
        }
        return duration.multipliedBy(WHOLE - _bonus).dividedBy(WHOLE);
    }
}
