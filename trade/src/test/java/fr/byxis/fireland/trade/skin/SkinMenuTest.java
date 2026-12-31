package fr.byxis.fireland.trade.skin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.trade.TradePermission;
import fr.byxis.fireland.trade.shop.PermissionArticle;
import java.sql.SQLException;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class SkinMenuTest
{
    private static final Instant NOW = Instant.parse("2027-01-03T12:00:00Z");
    private static final Instant TOMORROW = Instant.parse("2027-01-04T18:00:00Z");
    private static final int WINTER = 0;
    private static final int DESERT = 1;
    private static final int PREVIOUS = 45;
    private static final int FOLLOWING = 46;
    private static final int OTHER_VIEW = 49;
    private static final int DATE = 50;
    private static final int CANCEL = 51;

    private EconomyServer m_server;
    private SkinRepository m_skins;
    private PlayerMock m_anna;
    private final List<SkinRotation> m_changes = new ArrayList<>();

    @BeforeEach
    void setUp() throws SQLException
    {
        start(SkinTables.SKINS);
    }

    private void start(List<PermissionArticle> _skins) throws SQLException
    {
        m_server = new EconomyServer();
        SkinTables.create(m_server.database());
        m_skins = new SkinRepository(m_server.database().get(), _skins);
        m_server.register(new SkinCommand(m_server.commandSupport(), new SkinMenu(m_skins, m_server.background(),
                m_server.messages(), new RotationDate(InstantSource.fixed(NOW), ZoneOffset.UTC), ZoneOffset.UTC, m_changes::add)));
        m_anna = m_server.join("Anna");
        m_server.allow(m_anna, TradePermission.SKINS_MANAGE);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void openNext() throws CommandSyntaxException
    {
        m_server.run(m_anna, "skins");
        click(OTHER_VIEW, ClickType.LEFT);
    }

    private void click(int _slot, ClickType _type)
    {
        EconomyServer.click(m_anna, _slot, _type);
    }

    private ItemStack item(int _slot)
    {
        return m_anna.getOpenInventory().getTopInventory().getItem(_slot);
    }

    @Test
    void isOnlyForTheStaff()
    {
        PlayerMock bob = m_server.join("Bob");
        assertThrows(CommandSyntaxException.class, () -> m_server.run(bob, "skins"));
    }

    @Test
    void showsEverySkinWithItsState() throws CommandSyntaxException
    {
        m_server.run(m_anna, "skins");
        assertEquals(List.of("AK Winter", "skins.price", "skins.sale.chosen", "skins.next.left-out", "skins.sale.remove"),
                EconomyServer.icon(m_anna, WINTER));
        assertEquals(List.of("SCAR Été", "skins.price", "skins.sale.left-out", "skins.next.left-out", "skins.sale.add"),
                EconomyServer.icon(m_anna, 2));
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
        assertEquals(12, item(WINTER).getItemMeta().getCustomModelData());
        assertEquals(Material.LIME_STAINED_GLASS_PANE, item(WINTER + Menu.ROW_SIZE).getType());
        assertEquals(Material.GRAY_STAINED_GLASS_PANE, item(2 + Menu.ROW_SIZE).getType());
    }

    @Test
    void stopsAndStartsASaleAtOnce() throws CommandSyntaxException
    {
        m_server.run(m_anna, "skins");
        click(WINTER, ClickType.LEFT);
        assertEquals("skins.sale.left-out", EconomyServer.icon(m_anna, WINTER).get(2));
        assertFalse(m_skins.find().skins().getFirst().isOnSale());
        assertFalse(m_changes.getLast().skins().getFirst().isOnSale());

        click(WINTER + Menu.ROW_SIZE, ClickType.LEFT);
        assertTrue(m_skins.find().skins().getFirst().isOnSale());
    }

    @Test
    void changesNothingAfterThePermissionIsLost() throws CommandSyntaxException
    {
        m_server.run(m_anna, "skins");
        m_anna.addAttachment(m_server.plugin(), TradePermission.SKINS_MANAGE.path(), false);
        click(WINTER, ClickType.LEFT);
        assertTrue(m_skins.find().skins().getFirst().isOnSale());
    }

    @Test
    void preparesTheNextRotationWithoutTouchingTheSale() throws CommandSyntaxException
    {
        openNext();
        click(DESERT, ClickType.LEFT);
        click(DATE, ClickType.LEFT);

        SkinRotation rotation = m_skins.find();
        assertEquals(2, rotation.countOnSale());
        assertTrue(rotation.skins().get(DESERT).isNext());
        assertEquals(TOMORROW, rotation.startsAt());
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
        assertEquals("skins.date.value", EconomyServer.icon(m_anna, DATE).getFirst());
    }

    @Test
    void movesTheDateWithTheClicks() throws CommandSyntaxException
    {
        openNext();
        click(DESERT, ClickType.LEFT);
        click(DATE, ClickType.LEFT);
        click(DATE, ClickType.LEFT);
        click(DATE, ClickType.SHIFT_LEFT);
        assertEquals(Instant.parse("2027-01-05T19:00:00Z"), m_skins.find().startsAt());

        click(DATE, ClickType.SHIFT_RIGHT);
        click(DATE, ClickType.RIGHT);
        click(DATE, ClickType.RIGHT);
        click(DATE, ClickType.RIGHT);
        assertEquals(Instant.parse("2027-01-03T18:00:00Z"), m_skins.find().startsAt());
        assertEquals(List.of("skins.date.past"), EconomyServer.read(m_anna));
    }

    @Test
    void neverPlansAnEmptyRotation() throws CommandSyntaxException
    {
        openNext();
        click(DATE, ClickType.LEFT);
        assertEquals(List.of("skins.next.empty"), EconomyServer.read(m_anna));

        click(DESERT, ClickType.LEFT);
        click(DATE, ClickType.LEFT);
        click(DESERT, ClickType.LEFT);
        assertEquals(List.of("skins.next.empty"), EconomyServer.read(m_anna));
        assertEquals(1, m_skins.find().countNext());

        click(CANCEL, ClickType.LEFT);
        click(DESERT, ClickType.LEFT);
        assertEquals(new SkinRotation(m_skins.find().skins(), null), m_skins.find());
        assertEquals(0, m_skins.find().countNext());
    }

    @Test
    void sharesTheSkinsBetweenPages() throws CommandSyntaxException, SQLException
    {
        m_server.close();
        start(SkinTables.withMore(16));
        m_server.run(m_anna, "skins");
        click(FOLLOWING, ClickType.LEFT);
        assertEquals("Z15", EconomyServer.icon(m_anna, WINTER).getFirst());
        assertEquals(List.of(), EconomyServer.icon(m_anna, DESERT));

        click(WINTER, ClickType.LEFT);
        assertTrue(m_skins.find().skins().getLast().isOnSale());
        click(PREVIOUS, ClickType.LEFT);
        assertEquals("AK Winter", EconomyServer.icon(m_anna, WINTER).getFirst());
    }

    @Test
    void tellsWhenThereIsNoSkinOrNoDatabase() throws CommandSyntaxException, SQLException
    {
        m_server.close();
        start(List.of());
        m_server.run(m_anna, "skins");
        assertEquals(Material.BARRIER, item(22).getType());

        m_server.database().hide("trade_skins_on_sale");
        assertEquals(List.of("skins.unavailable"), m_server.run(m_anna, "skins"));
    }
}
