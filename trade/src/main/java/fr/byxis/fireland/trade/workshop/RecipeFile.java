package fr.byxis.fireland.trade.workshop;

import fr.byxis.fireland.core.config.ConfigurationFile;
import fr.byxis.fireland.trade.file.FileValues;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The recipes of the workshop, read from {@code recipes.yml}.
 */
public final class RecipeFile
{
    /** The name of the file. */
    public static final String NAME = "recipes.yml";

    private static final String CATEGORIES = "categories";
    private static final String RECIPES = "recipes";
    private static final String ITEMS_TO_LEARN = "items-to-learn";
    private static final String DURATION = "duration";
    private static final String EXPERIENCE = "experience";
    private static final String PLAN = "plan";
    private static final String CATEGORY = "category";
    private static final String MATERIALS = "materials";
    private static final Set<String> FILE_KEYS = Set.of(CATEGORIES, RECIPES);
    private static final Set<String> CATEGORY_KEYS = Set.of(ITEMS_TO_LEARN, DURATION, EXPERIENCE);
    private static final Set<String> RECIPE_KEYS = Set.of(PLAN, CATEGORY, MATERIALS, DURATION);

    private RecipeFile()
    {
    }

    /**
     * Read the file of the server folder, written from the shipped one the first time.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the recipes, by item
     * @throws IllegalStateException if a recipe is wrong
     */
    public static Map<String, Recipe> load(Path _folder, ClassLoader _resources)
    {
        return read(ConfigurationFile.load(_folder, NAME, _resources));
    }

    /**
     * Read the recipes of a file.
     *
     * @param _file the content of the file
     * @return the recipes, by item, in the order of the file
     * @throws IllegalStateException if a category or a recipe is wrong
     */
    public static Map<String, Recipe> read(ConfigurationSection _file)
    {
        FileValues file = FileValues.of(NAME, "the file", _file, FILE_KEYS);
        Map<String, RecipeCategory> categories = new HashMap<>();
        ConfigurationSection categorySection = file.section(CATEGORIES);
        for (String name : categorySection.getKeys(false))
        {
            FileValues category = FileValues.of(NAME, "the category " + name, categorySection.getConfigurationSection(name),
                    CATEGORY_KEYS);
            categories.put(name, new RecipeCategory(name, category.number(ITEMS_TO_LEARN, 1), category.duration(DURATION),
                    category.number(EXPERIENCE, 0)));
        }
        Map<String, Recipe> recipes = new LinkedHashMap<>();
        ConfigurationSection recipeSection = file.section(RECIPES);
        for (String item : recipeSection.getKeys(false))
        {
            recipes.put(item, readRecipe(item, recipeSection.getConfigurationSection(item), categories));
        }
        return recipes;
    }

    private static Recipe readRecipe(String _item, ConfigurationSection _section, Map<String, RecipeCategory> _categories)
    {
        FileValues recipe = FileValues.of(NAME, _item, _section, RECIPE_KEYS);
        RecipeCategory category = _categories.get(recipe.text(CATEGORY));
        recipe.check(category != null, "has an unknown category, " + recipe.text(CATEGORY));
        ConfigurationSection materialSection = recipe.section(MATERIALS);
        FileValues materials = FileValues.of(NAME, _item, materialSection, materialSection.getKeys(false));
        Map<String, Integer> costs = new HashMap<>();
        materials.keys().forEach(material -> costs.put(material, materials.number(material, 1)));
        recipe.check(!costs.isEmpty(), "needs at least one material");
        return new Recipe(_item, recipe.text(PLAN), category, costs,
                recipe.has(DURATION) ? recipe.duration(DURATION) : category.duration());
    }
}
