package fr.byxis.fireland.trade.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.util.Map;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RecipeFileTest
{
    private static final String CATEGORIES = """
            categories:
              A: { items-to-learn: 20, duration: 2h, experience: 100 }
              E: { items-to-learn: 2, duration: 30s, experience: 20 }
            """;

    private static Map<String, Recipe> read(String _recipes) throws InvalidConfigurationException
    {
        YamlConfiguration file = new YamlConfiguration();
        file.loadFromString(CATEGORIES + "recipes:\n" + _recipes);
        return RecipeFile.read(file);
    }

    @Test
    void takesTheDurationOfTheCategoryUnlessTheRecipeHasOne() throws InvalidConfigurationException
    {
        Map<String, Recipe> recipes = read("""
                  aa12: {plan: plan_aa12, category: A, materials: {scrap: 190}}
                  magazine_aa12: {plan: plan_magazine_aa12, category: A, materials: {scrap: 70, gunpowder: 32}, duration: 45s}
                """);

        RecipeCategory a = new RecipeCategory("A", 20, Duration.ofHours(2), 100);
        assertEquals(new Recipe("aa12", "plan_aa12", a, Map.of("scrap", 190), Duration.ofHours(2)), recipes.get("aa12"));
        assertEquals(new Recipe("magazine_aa12", "plan_magazine_aa12", a, Map.of("scrap", 70, "gunpowder", 32),
                Duration.ofSeconds(45)), recipes.get("magazine_aa12"));
    }

    @Test
    void readsTheMinutes() throws InvalidConfigurationException
    {
        Map<String, Recipe> recipes = read("  x: {plan: p, category: E, materials: {scrap: 1}, duration: 20m}\n");

        assertEquals(Duration.ofMinutes(20), recipes.get("x").duration());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "  x: {plan: p, category: Z, materials: {scrap: 1}}",
        "  x: {category: A, materials: {scrap: 1}}",
        "  x: {plan: p, category: A, materials: {}}",
        "  x: {plan: p, category: A, materials: {scrap: 0}}",
        "  x: {plan: p, category: A, materials: {scrap: 1}, duration: 3 days}",
        "  x: {plan: p, category: A, materials: {scrap: 1}, colour: red}"
    })
    void refusesAWrongRecipe(String _recipe)
    {
        assertThrows(IllegalStateException.class, () -> read(_recipe + "\n"));
    }
}
