package fr.byxis.fireland.trade.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.token.Purchase;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.trade.NamedItems;
import fr.byxis.fireland.trade.TradePermission;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ShopMenuTest
{
    private static final ItemArticle MP5 = new ItemArticle("hk_mp5", 1, 1500, 375, false);
    private static final ItemArticle BANDAGE = new ItemArticle("bandage", 1, 40, 0, false);
    private static final PermissionArticle DOG = new PermissionArticle("pet.dog", Material.WOLF_SPAWN_EGG, 0, "Dog",
            Currency.MONEY, 15000, false);
    private static final PermissionArticle CAT = new PermissionArticle("pet.cat", Material.CAT_SPAWN_EGG, 0, "Cat",
            Currency.TOKENS, 300, false);
    private static final Shop ARMORY = new Shop("armory", Side.NEUTRAL, false, List.of(MP5, BANDAGE),
            Map.of(Language.FRENCH, "Armurerie",
                    Language.ENGLISH, "Armory"));
    private static final Shop PETS = new Shop("pets", Side.NEUTRAL, false, List.of(DOG, CAT), Map.of(
            Language.FRENCH, "Familiers",
            Language.ENGLISH, "Pets"));
    private static final Shop SKINS = new Shop("skin", Side.NEUTRAL, false, List.of(
            new PermissionArticle("skin.gold", Material.NETHERITE_HOE, 0, "Gold", Currency.TOKENS, 150, false)), Map.of(
            Language.FRENCH, "Skins",
            Language.ENGLISH, "Skins"));
    private static final Shop LOOKS = new Shop("bunker_skin", Side.NEUTRAL, false, List.of(
            new PermissionArticle("look.cave", Material.DEEPSLATE, 0, "Cave", Currency.TOKENS, 500, false)), Map.of(
            Language.FRENCH, "Skins de bunker",
            Language.ENGLISH, "Bunker skins"));
    private static final List<ItemArticle> MANY = IntStream.range(0, ShopMenu.PER_PAGE + 1)
            .mapToObj(index -> new ItemArticle("item_" + index, 1, 10, 0, false)).toList();
    private static final Shop BAZAAR = new Shop("bazaar", Side.NEUTRAL, false, new ArrayList<>(MANY), Map.of(
            Language.FRENCH, "Bazar",
            Language.ENGLISH, "Bazaar"));
    private static final int NEXT_PAGE = 50;
    private static final int WEAPONS_TAB = 1;
    private static final int BUNKER_TAB = 4;
    private static final int PETS_TAB = 7;

    private EconomyServer m_server;
    private PlayerMock m_anna;
    private final Set<String> m_locked = new HashSet<>();
    private final Set<String> m_granted = new HashSet<>();

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        Set<String> ids = new HashSet<>(Set.of(MP5.item(), BANDAGE.item()));
        MANY.forEach(article -> ids.add(article.item()));
        Map<String, ItemCategory> categories = ids.stream()
                .collect(Collectors.toMap(Function.identity(), id -> ItemCategory.KEY));
        ItemCatalog catalog = new ItemCatalog(categories, List.of(new NamedItems(ids)));
        Customers customers = new Customers()
        {
            @Override
            public boolean canUse(Player _player, String _shop)
            {
                return !m_locked.contains(_shop);
            }

            @Override
            public int pricePercent(Player _player, Side _side)
            {
                return 100;
            }
        };
        Grants grants = new Grants()
        {
            @Override
            public boolean owns(Player _player, String _permission)
            {
                return m_granted.contains(_permission);
            }

            @Override
            public void grant(Player _player, String _permission)
            {
                m_granted.add(_permission);
            }

            @Override
            public void sell(Player _player, Purchase _purchase, String _permission, Runnable _onGiven)
            {
                m_granted.add(_permission);
                _onGiven.run();
            }
        };
        Shops shops = new Shops(Map.of(ARMORY.name(), ARMORY, PETS.name(), PETS, BAZAAR.name(), BAZAAR,
                SKINS.name(), SKINS, LOOKS.name(), LOOKS), catalog,
                m_server.wallet(), customers, grants, m_server.events());
        m_server.register(new ShopCommand(m_server.commandSupport(), shops, new ShopMenu(shops, m_server.messages())));
        m_anna = m_server.join("Anna");
        m_server.allow(m_anna, TradePermission.SHOP_OPEN);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void click(int _slot, ClickType _type)
    {
        EconomyServer.click(m_anna, _slot, _type);
    }

    private int countInInventory(String _name)
    {
        int count = 0;
        for (ItemStack item : m_anna.getInventory().getStorageContents())
        {
            if (item != null && item.hasItemMeta() && item.getItemMeta().hasDisplayName()
                    && _name.equals(PlainTextComponentSerializer.plainText()
                            .serialize(item.getItemMeta().displayName())))
            {
                count += item.getAmount();
            }
        }
        return count;
    }

    @Test
    void showsTheArticlesWithTheirPrices() throws CommandSyntaxException
    {
        m_server.run(m_anna, "shop armory");

        assertEquals(List.of("hk_mp5", "shop.price.buy", "shop.price.sell", "shop.click.buy", "shop.click.sell"),
                EconomyServer.icon(m_anna, ShopMenu.slotOf(0)));
        assertEquals(List.of("bandage", "shop.price.buy", "shop.click.buy"), EconomyServer.icon(m_anna, ShopMenu.slotOf(1)));
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
    }

    @Test
    void buysWithALeftClick() throws CommandSyntaxException
    {
        m_server.wallet().set(m_anna, "2000");
        m_server.run(m_anna, "shop armory");
        click(ShopMenu.slotOf(0), ClickType.LEFT);

        assertEquals(1, countInInventory("hk_mp5"));
        assertEquals(0, new BigDecimal("500").compareTo(m_server.wallet().balance(m_anna)));
        assertTrue(EconomyServer.read(m_anna).contains("shop.bought"));
    }

    @Test
    void refusesAPurchaseWithoutTheMoney() throws CommandSyntaxException
    {
        m_server.run(m_anna, "shop armory");
        click(ShopMenu.slotOf(0), ClickType.LEFT);

        assertEquals(0, countInInventory("hk_mp5"));
        assertTrue(EconomyServer.read(m_anna).contains("shop.not-enough"));
    }

    @Test
    void sellsOneWithARightClick() throws CommandSyntaxException
    {
        m_server.wallet().set(m_anna, "4000");
        m_server.run(m_anna, "shop armory");
        click(ShopMenu.slotOf(0), ClickType.LEFT);
        click(ShopMenu.slotOf(0), ClickType.LEFT);
        click(ShopMenu.slotOf(0), ClickType.RIGHT);

        assertEquals(1, countInInventory("hk_mp5"));
        assertEquals(0, new BigDecimal("1375").compareTo(m_server.wallet().balance(m_anna)));
        assertTrue(EconomyServer.read(m_anna).contains("shop.sold"));
    }

    @Test
    void saysWhenThereIsNothingToSell() throws CommandSyntaxException
    {
        m_server.run(m_anna, "shop armory");
        click(ShopMenu.slotOf(0), ClickType.SHIFT_RIGHT);

        assertTrue(EconomyServer.read(m_anna).contains("shop.nothing-to-sell"));
    }

    @Test
    void staysClosedBelowTheLevelOfTheShop() throws CommandSyntaxException
    {
        m_locked.add(ARMORY.name());
        List<String> messages = m_server.run(m_anna, "shop armory");

        assertFalse(EconomyServer.hasMenu(m_anna));
        assertTrue(messages.contains("shop.locked"));
    }

    @Test
    void opensAShopForAnotherPlayer() throws CommandSyntaxException
    {
        PlayerMock bob = m_server.join("Bob");
        m_server.run(m_anna, "shop armory Bob");

        assertTrue(EconomyServer.hasMenu(bob));
    }

    @Test
    void isOnlyForTheStaffAndTheMerchants()
    {
        PlayerMock bob = m_server.join("Bob");

        assertThrows(CommandSyntaxException.class, () -> m_server.run(bob, "shop armory"));
    }

    @Test
    void namesAnUnknownShop() throws CommandSyntaxException
    {
        assertTrue(m_server.run(m_anna, "shop nowhere").contains("shop.unknown"));
    }

    @Test
    void showsTheNextPageWithAnArrow() throws CommandSyntaxException
    {
        m_server.run(m_anna, "shop bazaar");
        assertEquals("item_0", EconomyServer.icon(m_anna, ShopMenu.slotOf(0)).getFirst());

        click(NEXT_PAGE, ClickType.LEFT);
        assertEquals("item_10", EconomyServer.icon(m_anna, ShopMenu.slotOf(0)).getFirst());
        assertEquals(List.of(), EconomyServer.icon(m_anna, ShopMenu.slotOf(1)));
    }

    @Test
    void sellsAPermissionAndThenShowsItAsOwned() throws CommandSyntaxException
    {
        m_server.run(m_anna, "shop pets");
        assertEquals(List.of("Cat", "shop.price.tokens"), EconomyServer.icon(m_anna, ShopMenu.slotOf(1)));
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));

        click(ShopMenu.slotOf(1), ClickType.LEFT);

        assertTrue(m_granted.contains(CAT.permission()));
        assertTrue(EconomyServer.read(m_anna).contains("shop.bought-skin"));
        assertEquals(List.of("Cat", "shop.owned-line"), EconomyServer.icon(m_anna, ShopMenu.slotOf(1)));
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
    }

    @Test
    void showsTheThreeTabsOfTheCosmeticShop() throws CommandSyntaxException
    {
        m_server.run(m_anna, "shop pets");

        assertEquals(List.of("shop.cosmetics.tab.weapons", "shop.cosmetics.tab.see"),
                EconomyServer.icon(m_anna, WEAPONS_TAB));
        assertEquals(List.of("shop.cosmetics.tab.bunker", "shop.cosmetics.tab.see"),
                EconomyServer.icon(m_anna, BUNKER_TAB));
        assertEquals(List.of("shop.cosmetics.tab.pets", "shop.cosmetics.tab.here"), EconomyServer.icon(m_anna, PETS_TAB));
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
    }

    @Test
    void changesOfTabWithAClick() throws CommandSyntaxException
    {
        m_server.run(m_anna, "shop skin");
        assertEquals("Gold", EconomyServer.icon(m_anna, ShopMenu.slotOf(0)).getFirst());

        click(BUNKER_TAB, ClickType.LEFT);

        assertEquals("Cave", EconomyServer.icon(m_anna, ShopMenu.slotOf(0)).getFirst());
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
    }

    @Test
    void keepsTheTabWhenTheOtherOneIsLocked() throws CommandSyntaxException
    {
        m_locked.add(LOOKS.name());
        m_server.run(m_anna, "shop skin");

        click(BUNKER_TAB, ClickType.LEFT);

        assertEquals("Gold", EconomyServer.icon(m_anna, ShopMenu.slotOf(0)).getFirst());
        assertTrue(EconomyServer.read(m_anna).contains("shop.locked"));
    }

    @Test
    void hasNoTabOutsideTheCosmeticShop() throws CommandSyntaxException
    {
        m_server.run(m_anna, "shop armory");

        assertEquals(List.of(), EconomyServer.icon(m_anna, WEAPONS_TAB));
    }
}
