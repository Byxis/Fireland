package fr.byxis.fireland.trade.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.Language;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class ShopFileTest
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

    private static Map<String, Shop> read(String _content) throws InvalidConfigurationException
    {
        YamlConfiguration file = new YamlConfiguration();
        file.loadFromString(_content);
        return ShopFile.read(file);
    }

    @Test
    void readsTheItemsOfAShopWithItsSide() throws InvalidConfigurationException
    {
        Map<String, Shop> shops = read("""
                smg_nation:
                  name: {fr: Boutique, en: Shop}
                  side: state
                  articles:
                  - {item: hk_mp5, price: 1500, sell: 375}
                  - {item: magazine_hk_mp5, amount: 2, price: 80, sell: 20, hidden: true}
                """);

        Shop shop = shops.get("smg_nation");
        assertEquals(Side.STATE, shop.side());
        assertEquals("Shop", shop.titleIn(Language.ENGLISH));
        assertEquals(List.of(new ItemArticle("hk_mp5", 1, 1500, 375, false),
                new ItemArticle("magazine_hk_mp5", 2, 80, 20, true)), shop.articles());
        assertEquals(1, shop.visibleArticles(Set.of()).size());
    }

    @Test
    void readsThePermissionsPaidWithTokensOrMoney() throws InvalidConfigurationException
    {
        Map<String, Shop> shops = read("""
                pets:
                  name: {fr: Boutique, en: Shop}
                  articles:
                  - {permission: mcpets.martyr, icon: SKELETON_SPAWN_EGG, name: <gray>Martyr, tokens: 200}
                  - {permission: mcpets.drone, icon: BAT_SPAWN_EGG, name: <gray>Drone, price: 20000}
                """);

        Shop shop = shops.get("pets");
        assertEquals(Side.NEUTRAL, shop.side());
        assertEquals(List.of(
                new PermissionArticle("mcpets.martyr", Material.SKELETON_SPAWN_EGG, 0, "<gray>Martyr", Currency.TOKENS, 200, false),
                new PermissionArticle("mcpets.drone", Material.BAT_SPAWN_EGG, 0, "<gray>Drone", Currency.MONEY, 20000, false)),
                shop.articles());
    }

    @Test
    void showsOnlyTheSkinsOnSaleInARotatingShop() throws InvalidConfigurationException
    {
        Shop shop = read("""
                skin:
                  name: {fr: Boutique, en: Shop}
                  rotation: true
                  articles:
                  - {permission: skin.ak, icon: NETHERITE_HOE, model: 4004, name: AK, tokens: 300, hidden: true}
                  - {permission: skin.m4, icon: NETHERITE_HOE, name: M4, tokens: 300}
                """).get("skin");

        assertTrue(shop.isRotating());
        assertEquals(4004, ((PermissionArticle) shop.articles().getFirst()).model());
        assertEquals(List.of(shop.articles().getFirst()), shop.visibleArticles(Set.of("skin.ak")));
        assertFalse(shop.isOnSale(shop.articles().get(1), Set.of("skin.ak")));
    }

    @Test
    void findsAnItemByItsIdentifier() throws InvalidConfigurationException
    {
        Shop shop = read("""
                armurier:
                  name: {fr: Boutique, en: Shop}
                  articles:
                  - {item: machete, price: 300, sell: 75}
                """).get("armurier");

        assertEquals(300, shop.findItem("machete").orElseThrow().price());
        assertTrue(shop.findItem("hk_mp5").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "a: {name: {fr: a, en: a}, side: north, articles: [{item: x, price: 1, sell: 0}]}",
        "a: {name: {fr: a, en: a}, articles: [{item: x, price: -1, sell: 0}]}",
        "a: {name: {fr: a, en: a}, articles: [{item: x, price: 10, sell: 11}]}",
        "a: {name: {fr: a, en: a}, articles: [{item: x, amount: 0, price: 1, sell: 0}]}",
        "a: {name: {fr: a, en: a}, articles: [{item: x, price: 1}]}",
        "a: {name: {fr: a, en: a}, articles: [{item: x, price: 1, sell: 0, colour: red}]}",
        "a: {name: {fr: a, en: a}, articles: [{permission: p, icon: STONE, name: n}]}",
        "a: {name: {fr: a, en: a}, articles: [{permission: p, icon: STONE, name: n, price: 1, tokens: 1}]}",
        "a: {name: {fr: a, en: a}, articles: [{permission: p, icon: NOT_A_BLOCK, name: n, tokens: 1}]}",
        "a: {name: {fr: a, en: a}, articles: [{item: x, price: 1, sell: 0}, {item: x, price: 2, sell: 0}]}",
        "a: {name: {fr: a, en: a}, articles: []}",
        "a: {articles: [{item: x, price: 1, sell: 0}]}",
        "a: {name: {fr: a}, articles: [{item: x, price: 1, sell: 0}]}"
    })
    void refusesAWrongShop(String _content)
    {
        assertThrows(IllegalStateException.class, () -> read(_content));
    }
}
