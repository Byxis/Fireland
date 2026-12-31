package fr.byxis.fireland.trade.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.trade.NamedItems;
import fr.byxis.fireland.trade.TradePermission;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class WorkshopMenuTest
{
    private static final RecipeCategory CATEGORY_E = new RecipeCategory("E", 2, Duration.ofSeconds(30), 20);
    private static final Recipe SYRINGE = new Recipe("antidote_syringe", "plan_antidote_syringe", CATEGORY_E,
            Map.of("scrap", 5), Duration.ofMinutes(20));
    private static final int FIRST_TRAY = WorkshopMenu.TRAYS.getFirst();

    private EconomyServer m_server;
    private PlayerMock m_anna;
    private NamedItems m_items;
    private final Map<UUID, Workbench> m_benches = new HashMap<>();
    private final List<Player> m_recycling = new ArrayList<>();
    private Instant m_now = Recipes.NOW;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_items = new NamedItems(Set.of("antidote_syringe", "plan_antidote_syringe", "scrap", "ak74"));
        ItemCatalog catalog = new ItemCatalog(Map.of("antidote_syringe", ItemCategory.MEDICINE, "plan_antidote_syringe",
                ItemCategory.PLAN, "scrap", ItemCategory.MATERIAL, "ak74", ItemCategory.FIREARM), List.of(m_items));
        Workbenches benches = new Workbenches()
        {
            @Override
            public Optional<Workbench> find(UUID _player)
            {
                return Optional.ofNullable(m_benches.get(_player));
            }

            @Override
            public Workbench update(UUID _player, UnaryOperator<Workbench> _change)
            {
                return m_benches.compute(_player, (player, current) -> _change.apply(current == null ? Workbench.EMPTY : current));
            }
        };
        InstantSource clock = () -> m_now;
        Workshop workshop = new Workshop(Map.of(SYRINGE.item(), SYRINGE), catalog, benches, new BreakRisk(0, new Random(1)),
                clock, (player, purchase, deliver) -> deliver.run(), m_server.events());
        WorkshopMenu menu = new WorkshopMenu(workshop, catalog, clock, m_server.messages(),
                new RepairMenu(new WeaponRepairs(catalog, Map.of()), m_server.messages()), m_recycling::add);
        m_server.register(new WorkshopCommand(m_server.commandSupport(), workshop, menu));
        m_anna = m_server.join("Anna");
        m_server.allow(m_anna, TradePermission.WORKSHOP_OPEN);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void give(String _id, int _amount)
    {
        m_anna.getInventory().addItem(m_items.create(_id).orElseThrow().asQuantity(_amount));
    }

    private void click(int _slot, ClickType _type)
    {
        EconomyServer.click(m_anna, _slot, _type);
    }

    @Test
    void showsAnEmptyBenchWithItsTrays() throws CommandSyntaxException
    {
        m_server.run(m_anna, "workshop");

        assertEquals(List.of("workshop.tray.empty"), EconomyServer.icon(m_anna, FIRST_TRAY));
        assertEquals(List.of("workshop.tray.locked", "workshop.tray.locked-about"),
                EconomyServer.icon(m_anna, WorkshopMenu.TRAYS.get(1)));
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
    }

    @Test
    void startsAnItemFromTheRecipesAndShowsItOnTheBench() throws CommandSyntaxException
    {
        give("plan_antidote_syringe", 1);
        give("scrap", 5);
        m_server.run(m_anna, "workshop");
        click(WorkshopMenu.RECIPES_SLOT, ClickType.LEFT);
        assertEquals("antidote_syringe", EconomyServer.icon(m_anna, 0).getFirst());

        click(0, ClickType.LEFT);

        assertTrue(EconomyServer.read(m_anna).contains("workshop.craft.started"));
        assertEquals(List.of("antidote_syringe", "workshop.craft.wait", "workshop.speed-up"),
                EconomyServer.icon(m_anna, FIRST_TRAY));
    }

    @Test
    void givesTheItemOnceReady() throws CommandSyntaxException
    {
        m_benches.put(m_anna.getUniqueId(), Workbench.EMPTY.start(Craft.start(SYRINGE, m_now, m_now.plusSeconds(60))));
        m_now = m_now.plusSeconds(61);
        m_server.run(m_anna, "workshop");
        assertEquals(List.of("antidote_syringe", "workshop.craft.ready"), EconomyServer.icon(m_anna, FIRST_TRAY));

        click(FIRST_TRAY, ClickType.LEFT);

        assertTrue(EconomyServer.read(m_anna).contains("workshop.craft.taken"));
        assertTrue(m_anna.getInventory().containsAtLeast(m_items.create("antidote_syringe").orElseThrow(), 1));
        assertEquals(List.of("workshop.tray.empty"), EconomyServer.icon(m_anna, FIRST_TRAY));
    }

    @Test
    void speedsUpAnItemInProgress() throws CommandSyntaxException
    {
        m_benches.put(m_anna.getUniqueId(), Workbench.EMPTY.start(Craft.start(SYRINGE, m_now, m_now.plusSeconds(3600))));
        m_server.run(m_anna, "workshop");

        click(FIRST_TRAY, ClickType.LEFT);

        assertTrue(EconomyServer.read(m_anna).contains("workshop.sped-up"));
        assertTrue(m_benches.get(m_anna.getUniqueId()).crafts().getFirst().isProtected());
    }

    @Test
    void repairsAWeaponChosenFromTheBench() throws CommandSyntaxException
    {
        ItemStack weapon = m_items.create("ak74").orElseThrow().withType(Material.IRON_SWORD);
        weapon.editMeta(Damageable.class, meta ->
        {
            meta.setMaxDamage(100);
            meta.setDamage(10);
        });
        m_anna.getInventory().setItem(0, weapon);
        give("scrap", 8);
        m_server.run(m_anna, "workshop");

        click(WorkshopMenu.REPAIR_SLOT, ClickType.LEFT);
        assertEquals(List.of("ak74", "workshop.repair.wear", "workshop.repair.price", "workshop.repair.click"),
                EconomyServer.icon(m_anna, 0));
        click(0, ClickType.LEFT);

        assertTrue(EconomyServer.read(m_anna).contains("workshop.repair.done"));
        assertEquals(List.of("workshop.repair.nothing"), EconomyServer.icon(m_anna, 22));
        assertFalse(m_anna.getInventory().containsAtLeast(m_items.create("scrap").orElseThrow(), 1));
    }

    @Test
    void opensTheRecycler() throws CommandSyntaxException
    {
        m_server.run(m_anna, "workshop");
        click(WorkshopMenu.RECYCLING_SLOT, ClickType.LEFT);

        assertEquals(List.of(m_anna), m_recycling);
    }

    @Test
    void saysHowManyItemsAreLeftBeforeLearning() throws CommandSyntaxException
    {
        give("plan_antidote_syringe", 1);
        m_server.run(m_anna, "workshop");
        click(WorkshopMenu.RECIPES_SLOT, ClickType.LEFT);
        click(0, ClickType.RIGHT);

        assertTrue(EconomyServer.read(m_anna).contains("workshop.recipes.not-yet-learned"));
        assertFalse(m_benches.getOrDefault(m_anna.getUniqueId(), Workbench.EMPTY).progress(SYRINGE.item()).isKnown());
    }

    @Test
    void letsTheStaffTeachAndForgetEveryRecipe() throws CommandSyntaxException
    {
        m_server.allow(m_anna, TradePermission.WORKSHOP_MANAGE);
        PlayerMock bob = m_server.join("Bob");

        m_server.run(m_anna, "workshop learn Bob all");
        assertTrue(m_benches.get(bob.getUniqueId()).progress(SYRINGE.item()).isKnown());

        m_server.run(m_anna, "workshop forget Bob antidote_syringe");
        assertFalse(m_benches.get(bob.getUniqueId()).progress(SYRINGE.item()).isKnown());
    }

    @Test
    void keepsTheRecipesForTheStaff()
    {
        assertThrows(CommandSyntaxException.class, () -> m_server.run(m_anna, "workshop learn Anna all"));
    }

    @Test
    void writesTheTimeLeftInMinutesAndHours()
    {
        assertEquals("1 min", WorkshopMenu.timeText(Duration.ofSeconds(10)));
        assertEquals("59 min", WorkshopMenu.timeText(Duration.ofMinutes(59)));
        assertEquals("1 h 05", WorkshopMenu.timeText(Duration.ofMinutes(65)));
    }
}
