package fr.byxis.fireland.trade.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RecipeTest
{
    private static final Duration TEN_MINUTES = Duration.ofMinutes(10);

    @Test
    void isRefusedWhenOneMaterialIsMissing()
    {
        Recipe bandage = Recipes.bandage();

        assertTrue(bandage.isPaidBy(Map.of("scrap", 10, "medicine", 2)));
        assertFalse(bandage.isPaidBy(Map.of("scrap", 64, "medicine", 1)));
        assertFalse(bandage.isPaidBy(Map.of("scrap", 64)));
    }

    @Test
    void isFasterWithABonus()
    {
        Recipe recipe = new Recipe("ak47", "plan_ak47", Recipes.CATEGORY_D, Map.of("scrap", 1), TEN_MINUTES);

        assertEquals(TEN_MINUTES, recipe.durationWithBonus(0));
        assertEquals(Duration.ofSeconds(510), recipe.durationWithBonus(15));
    }

    @Test
    void refusesABonusThatIsNotAPercentage()
    {
        Recipe recipe = Recipes.ak47();

        assertThrows(IllegalArgumentException.class, () -> recipe.durationWithBonus(-1));
        assertThrows(IllegalArgumentException.class, () -> recipe.durationWithBonus(101));
    }

    @Test
    void refusesARecipeThatCostsNothing()
    {
        Map<String, Integer> nothing = Map.of();
        Map<String, Integer> zero = Map.of("scrap", 0);

        assertThrows(IllegalArgumentException.class,
                () -> new Recipe("ak47", "plan_ak47", Recipes.CATEGORY_D, nothing, TEN_MINUTES));
        assertThrows(IllegalArgumentException.class,
                () -> new Recipe("ak47", "plan_ak47", Recipes.CATEGORY_D, zero, TEN_MINUTES));
    }

    @Test
    void refusesANegativeDuration()
    {
        Map<String, Integer> materials = Map.of("scrap", 1);
        Duration negative = Duration.ofSeconds(-1);

        assertThrows(IllegalArgumentException.class,
                () -> new Recipe("ak47", "plan_ak47", Recipes.CATEGORY_D, materials, negative));
    }

    @Test
    void refusesACategoryThatCannotBeLearned()
    {
        assertThrows(IllegalArgumentException.class, () -> new RecipeCategory("D", 0, TEN_MINUTES, 40));
        assertThrows(IllegalArgumentException.class, () -> new RecipeCategory("D", 5, TEN_MINUTES, -1));
    }
}
