package fr.byxis.fireland.trade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.trade.recycling.RecyclingFile;
import fr.byxis.fireland.trade.recycling.RecyclingRules;
import fr.byxis.fireland.trade.shop.Currency;
import fr.byxis.fireland.trade.shop.ItemArticle;
import fr.byxis.fireland.trade.shop.PermissionArticle;
import fr.byxis.fireland.trade.shop.Shop;
import fr.byxis.fireland.trade.shop.ShopFile;
import fr.byxis.fireland.trade.workshop.Recipe;
import fr.byxis.fireland.trade.workshop.RecipeFile;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class ShippedFilesTest
{
    @BeforeAll
    static void startServer()
    {
        MockBukkit.mock();
    }

    @AfterAll
    static void stopServer()
    {
        MockBukkit.unmock();
    }

    private static final Path CATALOG = Path.of("..", "items", "src", "main", "resources", "items.yml");

    private static Set<String> m_items;

    @BeforeAll
    static void readCatalog() throws IOException, InvalidConfigurationException
    {
        YamlConfiguration catalog = new YamlConfiguration();
        catalog.loadFromString(Files.readString(CATALOG));
        m_items = new HashSet<>();
        catalog.getKeys(false).forEach(section ->
                m_items.addAll(Objects.requireNonNull(catalog.getConfigurationSection(section)).getKeys(false)));
    }

    private static YamlConfiguration shipped(String _name) throws IOException, InvalidConfigurationException
    {
        try (InputStream stream = ShippedFilesTest.class.getClassLoader().getResourceAsStream(_name))
        {
            YamlConfiguration file = new YamlConfiguration();
            file.load(new InputStreamReader(Objects.requireNonNull(stream, _name), StandardCharsets.UTF_8));
            return file;
        }
    }

    private static void assertKnown(Stream<String> _ids)
    {
        Set<String> unknown = new TreeSet<>(_ids.filter(id -> !m_items.contains(id)).toList());
        assertTrue(unknown.isEmpty(), () -> "Not in items.yml: " + unknown);
    }

    @Test
    void sellsOnlyItemsOfTheCatalog() throws IOException, InvalidConfigurationException
    {
        Map<String, Shop> shops = ShopFile.read(shipped("shops.yml"));

        assertEquals(21, shops.size());
        assertKnown(shops.values().stream()
                .flatMap(shop -> shop.articles().stream())
                .filter(ItemArticle.class::isInstance)
                .map(article -> ((ItemArticle) article).item()));
    }

    @Test
    void sellsEachLookOfTheBunkersForFiveHundredTokens() throws IOException, InvalidConfigurationException
    {
        Shop shop = ShopFile.read(shipped("shops.yml")).get("bunker_skin");

        List<PermissionArticle> looks = shop.articles().stream().map(PermissionArticle.class::cast).toList();
        assertEquals(Stream.of("tropical", "aquatique", "luxueux", "catacombes", "mycelien", "magmatique", "militaire",
                "futuriste", "caverne", "glace").map(look -> "fireland.bunker.skin." + look).toList(),
                looks.stream().map(PermissionArticle::permission).toList());
        assertTrue(looks.stream().allMatch(look -> look.currency() == Currency.TOKENS && look.price() == 500));
    }

    @Test
    void makesOnlyItemsOfTheCatalog() throws IOException, InvalidConfigurationException
    {
        Map<String, Recipe> recipes = RecipeFile.read(shipped("recipes.yml"));

        assertEquals(139, recipes.size());
        assertKnown(recipes.values().stream().flatMap(recipe -> Stream.concat(
                Stream.of(recipe.item(), recipe.plan()), recipe.materials().keySet().stream())));
    }

    @Test
    void recyclesIntoMaterialsOfTheCatalog() throws IOException, InvalidConfigurationException
    {
        RecyclingRules rules = RecyclingFile.read(shipped("recycling.yml"));

        assertKnown(Stream.concat(rules.materials().stream(), rules.items().stream()));
    }
}
