package fr.byxis.fireland.trade.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.event.RecordingEventPublisher;
import fr.byxis.fireland.economy.token.Purchase;
import fr.byxis.fireland.economy.wallet.MemoryWallet;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.trade.NamedItems;
import fr.byxis.fireland.trade.TradePermission;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ShopsTest
{
    private static final ItemArticle MP5 = new ItemArticle("hk_mp5", 1, 1500, 375, false);
    private static final ItemArticle BOLTS = new ItemArticle("crossbow_bolt", 4, 40, 2, false);
    private static final ItemArticle SECRET = new ItemArticle("secret", 1, 10, 1, true);
    private static final PermissionArticle SKIN = new PermissionArticle("skin.ak", Material.NETHERITE_HOE, 0, "AK",
            Currency.TOKENS, 300, false);
    private static final PermissionArticle DOG = new PermissionArticle("pet.dog", Material.WOLF_SPAWN_EGG, 0, "Dog",
            Currency.MONEY, 15000, false);
    private static final Shop SMG = new Shop("smg_nation", Side.STATE, false, List.of(MP5, BOLTS, SECRET), Map.of());
    private static final Shop PETS = new Shop("pets", Side.NEUTRAL, false, List.of(SKIN, DOG), Map.of());

    private ServerMock m_server;
    private PlayerMock m_anna;
    private MemoryWallet m_wallet;
    private NamedItems m_items;
    private RecordingEventPublisher m_events;
    private final Set<String> m_locked = new HashSet<>();
    private final Set<String> m_granted = new HashSet<>();
    private final List<Integer> m_tokenCharges = new ArrayList<>();
    private boolean m_isTokenPaymentAccepted = true;
    private int m_percent = 100;
    private Shops m_shops;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_anna = m_server.addPlayer("Anna");
        m_wallet = new MemoryWallet();
        m_items = new NamedItems(Set.of("hk_mp5", "crossbow_bolt", "secret"));
        m_events = new RecordingEventPublisher();
        ItemCatalog catalog = new ItemCatalog(Map.of("hk_mp5", ItemCategory.FIREARM, "crossbow_bolt",
                ItemCategory.AMMUNITION, "secret", ItemCategory.KEY), List.of(m_items));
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
                return m_percent;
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
                m_tokenCharges.add(_purchase.price());
                if (m_isTokenPaymentAccepted)
                {
                    m_granted.add(_permission);
                    _onGiven.run();
                }
            }
        };
        m_shops = new Shops(Map.of(SMG.name(), SMG, PETS.name(), PETS), catalog, m_wallet, customers, grants, m_events);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private int count(String _id)
    {
        return Arrays.stream(m_anna.getInventory().getStorageContents())
                .filter(item -> item != null && m_shops.identify(item).equals(Optional.of(_id)))
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    private void give(String _id, int _amount)
    {
        m_anna.getInventory().addItem(m_items.create(_id).orElseThrow().asQuantity(_amount));
    }

    @Test
    void sellsAnItemAndTellsTheOtherModules()
    {
        m_wallet.set(m_anna, "2000");

        assertEquals(PurchaseResult.BOUGHT, m_shops.buy(m_anna, SMG, BOLTS, new BigDecimal("40")));

        assertEquals(4, count("crossbow_bolt"));
        assertEquals(0, new BigDecimal("1960").compareTo(m_wallet.balance(m_anna)));
        ItemBoughtEvent event = (ItemBoughtEvent) m_events.events().getFirst();
        assertEquals("crossbow_bolt", event.getArticle());
        assertEquals(4, event.getAmount());
        assertEquals(0, new BigDecimal("40").compareTo(event.getPrice()));
    }

    @Test
    void appliesThePriceOfThePlayer()
    {
        m_wallet.set(m_anna, "2000");
        m_percent = 90;

        assertEquals(PurchaseResult.BOUGHT, m_shops.buy(m_anna, SMG, MP5, new BigDecimal("1350")));

        assertEquals(0, new BigDecimal("650").compareTo(m_wallet.balance(m_anna)));
    }

    @Test
    void refusesWithoutChangingAnythingWhenThePlayerCannotPay()
    {
        m_wallet.set(m_anna, "1499.99");

        assertEquals(PurchaseResult.NOT_ENOUGH_MONEY, m_shops.buy(m_anna, SMG, MP5, new BigDecimal("1500")));

        assertEquals(0, count("hk_mp5"));
        assertTrue(m_wallet.changes().isEmpty());
        assertTrue(m_events.events().isEmpty());
    }

    @Test
    void refusesALockedShopBeforeAnything()
    {
        m_wallet.set(m_anna, "2000");
        m_locked.add("smg_nation");

        assertEquals(PurchaseResult.LOCKED, m_shops.buy(m_anna, SMG, MP5, new BigDecimal("1500")));

        assertTrue(m_wallet.changes().isEmpty());
    }

    @Test
    void refusesAHiddenArticle()
    {
        m_wallet.set(m_anna, "2000");

        assertEquals(PurchaseResult.UNAVAILABLE, m_shops.buy(m_anna, SMG, SECRET, new BigDecimal("10")));

        assertTrue(m_wallet.changes().isEmpty());
    }

    @Test
    void refusesAFullInventoryBeforeThePayment()
    {
        m_wallet.set(m_anna, "2000");
        for (int slot = 0; slot < 36; slot++)
        {
            m_anna.getInventory().setItem(slot, new ItemStack(Material.STONE, 64));
        }

        assertEquals(PurchaseResult.NO_SPACE, m_shops.buy(m_anna, SMG, MP5, new BigDecimal("1500")));

        assertTrue(m_wallet.changes().isEmpty());
    }

    @Test
    void refusesWhenThePriceWentUpSinceTheMenuOpened()
    {
        m_wallet.set(m_anna, "2000");
        m_percent = 105;

        assertEquals(PurchaseResult.PRICE_CHANGED, m_shops.buy(m_anna, SMG, MP5, new BigDecimal("1500")));

        assertTrue(m_wallet.changes().isEmpty());
    }

    @Test
    void refusesAnItemThatCannotBeCreated()
    {
        m_wallet.set(m_anna, "2000");
        m_items.breakDown();

        assertEquals(PurchaseResult.UNAVAILABLE, m_shops.buy(m_anna, SMG, MP5, new BigDecimal("1500")));

        assertTrue(m_wallet.changes().isEmpty());
    }

    @Test
    void givesForFreeToAnAdministratorInCreativeMode()
    {
        m_anna.setGameMode(GameMode.CREATIVE);
        m_anna.addAttachment(MockBukkit.createMockPlugin(), TradePermission.FREE.path(), true);

        assertEquals(PurchaseResult.BOUGHT, m_shops.buy(m_anna, SMG, MP5, new BigDecimal("1500")));

        assertEquals(1, count("hk_mp5"));
        assertTrue(m_wallet.changes().isEmpty());
    }

    @Test
    void neverGivesForFreeToAPlayerInCreativeMode()
    {
        m_anna.setGameMode(GameMode.CREATIVE);

        assertEquals(PurchaseResult.NOT_ENOUGH_MONEY, m_shops.buy(m_anna, SMG, MP5, new BigDecimal("1500")));
    }

    @Test
    void buysBackOneItem()
    {
        give("crossbow_bolt", 10);

        Sale sale = m_shops.sell(m_anna, SMG, BOLTS, false);

        assertEquals(1, sale.count());
        assertEquals(0, new BigDecimal("2").compareTo(sale.paid()));
        assertEquals(9, count("crossbow_bolt"));
        assertEquals(0, new BigDecimal("2").compareTo(m_wallet.balance(m_anna)));
        assertEquals(1, ((ItemSoldEvent) m_events.events().getFirst()).getAmount());
    }

    @Test
    void buysBackAtMostSixtyFourItemsFromSeveralPiles()
    {
        give("crossbow_bolt", 40);
        give("crossbow_bolt", 30);
        m_anna.getInventory().setItem(20, m_items.create("crossbow_bolt").orElseThrow().asQuantity(30));

        Sale sale = m_shops.sell(m_anna, SMG, BOLTS, true);

        assertEquals(64, sale.count());
        assertEquals(36, count("crossbow_bolt"));
        assertEquals(0, new BigDecimal("128").compareTo(m_wallet.balance(m_anna)));
    }

    @Test
    void buysBackWithoutChangeWhenThePlayerHasNone()
    {
        Sale sale = m_shops.sell(m_anna, SMG, BOLTS, true);

        assertEquals(0, sale.count());
        assertTrue(m_wallet.changes().isEmpty());
        assertTrue(m_events.events().isEmpty());
    }

    @Test
    void givesTheItemsBackWhenThePaymentFails()
    {
        give("crossbow_bolt", 10);
        m_wallet.breakDown();

        Sale sale = m_shops.sell(m_anna, SMG, BOLTS, true);

        assertEquals(0, sale.count());
        assertEquals(10, count("crossbow_bolt"));
    }

    @Test
    void buysBackAtEightyPercentOfTheDiscountedPrice()
    {
        ItemArticle pass = new ItemArticle("hk_mp5", 1, 1000, 900, false);
        Shop shop = new Shop("passr", Side.STATE, false, List.of(pass), Map.of());
        give("hk_mp5", 1);
        m_percent = 80;

        Sale sale = m_shops.sell(m_anna, shop, pass, false);

        assertEquals(0, new BigDecimal("640").compareTo(sale.paid()));
    }

    @Test
    void sellsASkinWithTokensOnlyOnce()
    {
        List<PurchaseResult> results = new ArrayList<>();

        m_shops.buy(m_anna, PETS, SKIN, results::add);
        m_shops.buy(m_anna, PETS, SKIN, results::add);

        assertEquals(List.of(PurchaseResult.BOUGHT, PurchaseResult.OWNED), results);
        assertEquals(List.of(300), m_tokenCharges);
        assertTrue(m_granted.contains("skin.ak"));
    }

    @Test
    void neverGrantsASkinThatWasNotPaid()
    {
        m_isTokenPaymentAccepted = false;
        List<PurchaseResult> results = new ArrayList<>();

        m_shops.buy(m_anna, PETS, SKIN, results::add);

        assertTrue(results.isEmpty());
        assertFalse(m_granted.contains("skin.ak"));
    }

    @Test
    void sellsASkinOfARotatingShopOnlyWhileItIsOnSale()
    {
        Shop skins = new Shop("skin", Side.NEUTRAL, true, List.of(SKIN), Map.of());
        List<PurchaseResult> results = new ArrayList<>();

        m_shops.buy(m_anna, skins, SKIN, results::add);
        m_shops.putOnSale(Set.of("skin.ak"));
        m_shops.buy(m_anna, skins, SKIN, results::add);

        assertEquals(List.of(PurchaseResult.UNAVAILABLE, PurchaseResult.BOUGHT), results);
        assertEquals(List.of(300), m_tokenCharges);
        assertEquals(List.of(SKIN), m_shops.visibleArticles(skins));
    }

    @Test
    void sellsAFamiliarWithMoneyWithoutDiscount()
    {
        m_wallet.set(m_anna, "15000");
        m_percent = 80;
        List<PurchaseResult> results = new ArrayList<>();

        m_shops.buy(m_anna, PETS, DOG, results::add);

        assertEquals(List.of(PurchaseResult.BOUGHT), results);
        assertEquals(0, BigDecimal.ZERO.compareTo(m_wallet.balance(m_anna)));
        assertTrue(m_granted.contains("pet.dog"));
    }
}
