package fr.byxis.fireland.trade.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.event.RecordingEventPublisher;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.trade.NamedItems;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class WorkshopTest
{
    private static final RecipeCategory CATEGORY_E = new RecipeCategory("E", 2, Duration.ofSeconds(30), 20);
    private static final Recipe SYRINGE = new Recipe("antidote_syringe", "plan_antidote_syringe", CATEGORY_E,
            Map.of("scrap", 5, "medicine", 8), Duration.ofMinutes(20));

    private PlayerMock m_anna;
    private NamedItems m_items;
    private RecordingEventPublisher m_events;
    private final Map<UUID, Workbench> m_benches = new HashMap<>();
    private final List<Integer> m_tokenCharges = new ArrayList<>();
    private Instant m_now = Recipes.NOW;
    private int m_breakPercent;
    private Map<String, Recipe> m_recipes = Map.of(SYRINGE.item(), SYRINGE);

    @BeforeEach
    void setUp()
    {
        m_anna = MockBukkit.mock().addPlayer("Anna");
        m_items = new NamedItems(Set.of("antidote_syringe", "plan_antidote_syringe", "scrap", "medicine"));
        m_events = new RecordingEventPublisher();
        m_benches.put(m_anna.getUniqueId(), Workbench.EMPTY);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private Workshop workshop()
    {
        ItemCatalog catalog = new ItemCatalog(Map.of("antidote_syringe", ItemCategory.MEDICINE, "plan_antidote_syringe",
                ItemCategory.PLAN, "scrap", ItemCategory.MATERIAL, "medicine", ItemCategory.MATERIAL), List.of(m_items));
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
                return m_benches.merge(_player, Workbench.EMPTY, (current, empty) -> _change.apply(current));
            }
        };
        InstantSource clock = () -> m_now;
        return new Workshop(m_recipes, catalog, benches, new BreakRisk(m_breakPercent, new Random(1)), clock,
                (player, purchase, deliver) ->
                {
                    m_tokenCharges.add(purchase.price());
                    deliver.run();
                }, m_events);
    }

    private void give(String _id, int _amount)
    {
        m_anna.getInventory().addItem(m_items.create(_id).orElseThrow().asQuantity(_amount));
    }

    private int count(String _id)
    {
        return Arrays.stream(m_anna.getInventory().getStorageContents())
                .filter(item -> item != null && m_items.identify(item).equals(Optional.of(_id)))
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    private Workbench bench()
    {
        return m_benches.get(m_anna.getUniqueId());
    }

    private void allowCrafts(int _limit)
    {
        m_anna.addAttachment(MockBukkit.createMockPlugin(), "fireland.workshop.craftlimit." + _limit, true);
    }

    @Test
    void startsWithThePlanAndTakesTheMaterials()
    {
        give("plan_antidote_syringe", 1);
        give("scrap", 7);
        give("medicine", 8);

        assertEquals(CraftResult.STARTED, workshop().start(m_anna, SYRINGE));

        assertEquals(2, count("scrap"));
        assertEquals(0, count("medicine"));
        assertEquals(1, count("plan_antidote_syringe"));
        Craft craft = bench().crafts().getFirst();
        assertEquals(m_now.plus(Duration.ofMinutes(20)), craft.readyAt());
    }

    @Test
    void refusesWithoutThePlanUnlessTheRecipeIsKnown()
    {
        give("scrap", 5);
        give("medicine", 8);

        assertEquals(CraftResult.UNKNOWN_RECIPE, workshop().start(m_anna, SYRINGE));

        m_benches.put(m_anna.getUniqueId(), Workbench.EMPTY.learn(SYRINGE.item()));
        assertEquals(CraftResult.STARTED, workshop().start(m_anna, SYRINGE));
    }

    @Test
    void refusesAKnownRecipeWithoutTheMaterials()
    {
        m_benches.put(m_anna.getUniqueId(), Workbench.EMPTY.learn(SYRINGE.item()));
        give("scrap", 5);
        give("medicine", 7);

        assertEquals(CraftResult.MISSING_MATERIALS, workshop().start(m_anna, SYRINGE));

        assertEquals(5, count("scrap"));
        assertTrue(bench().crafts().isEmpty());
    }

    @Test
    void refusesAboveTheLimitOfThePlayer()
    {
        m_benches.put(m_anna.getUniqueId(), Workbench.EMPTY.learn(SYRINGE.item()));
        give("scrap", 64);
        give("medicine", 64);
        allowCrafts(2);
        Workshop workshop = workshop();

        assertEquals(CraftResult.STARTED, workshop.start(m_anna, SYRINGE));
        assertEquals(CraftResult.STARTED, workshop.start(m_anna, SYRINGE));
        assertEquals(CraftResult.NO_ROOM, workshop.start(m_anna, SYRINGE));
    }

    @Test
    void worksFasterWithABonus()
    {
        give("plan_antidote_syringe", 1);
        give("scrap", 5);
        give("medicine", 8);
        m_anna.addAttachment(MockBukkit.createMockPlugin(), "fireland.workshop.reduction.15", true);

        workshop().start(m_anna, SYRINGE);

        assertEquals(m_now.plus(Duration.ofMinutes(17)), bench().crafts().getFirst().readyAt());
    }

    private Craft started()
    {
        give("plan_antidote_syringe", 1);
        give("scrap", 5);
        give("medicine", 8);
        workshop().start(m_anna, SYRINGE);
        return bench().crafts().getFirst();
    }

    @Test
    void givesTheItemOnlyWhenItIsReady()
    {
        Craft craft = started();

        assertEquals(CraftResult.NOT_READY, workshop().take(m_anna, craft.id()));

        m_now = craft.readyAt();
        assertEquals(CraftResult.TAKEN, workshop().take(m_anna, craft.id()));
        assertEquals(1, count("antidote_syringe"));
        assertEquals(1, bench().progress(SYRINGE.item()).made());
        assertTrue(bench().crafts().isEmpty());
        assertFalse(((ItemCraftedEvent) m_events.events().getFirst()).isBroken());
        assertEquals(CraftResult.NOT_READY, workshop().take(m_anna, craft.id()));
    }

    @Test
    void countsABrokenItemForTheLearningOnly()
    {
        Craft craft = started();
        m_now = craft.readyAt();
        m_breakPercent = 100;

        assertEquals(CraftResult.BROKEN, workshop().take(m_anna, craft.id()));

        assertEquals(0, count("antidote_syringe"));
        assertEquals(1, bench().progress(SYRINGE.item()).made());
        assertTrue(((ItemCraftedEvent) m_events.events().getFirst()).isBroken());
    }

    @Test
    void keepsTheItemWhileTheInventoryIsFull()
    {
        Craft craft = started();
        m_now = craft.readyAt();
        for (int slot = 0; slot < 36; slot++)
        {
            m_anna.getInventory().setItem(slot, new ItemStack(Material.STONE, 64));
        }

        assertEquals(CraftResult.NO_SPACE, workshop().take(m_anna, craft.id()));

        assertEquals(1, bench().crafts().size());
    }

    @Test
    void givesTheMaterialsBackWhenTheRecipeWasRemoved()
    {
        Craft craft = started();
        m_recipes = Map.of();

        assertEquals(CraftResult.REFUNDED, workshop().take(m_anna, craft.id()));

        assertEquals(5, count("scrap"));
        assertEquals(8, count("medicine"));
        assertTrue(bench().crafts().isEmpty());
    }

    @Test
    void speedsUpWithATokenAndRemovesTheRisk()
    {
        Craft craft = started();

        List<String> paid = new ArrayList<>();
        assertEquals(CraftResult.SPED_UP, workshop().speedUp(m_anna, craft.id(), () -> paid.add("paid")));
        assertEquals(List.of("paid"), paid);

        Craft faster = bench().crafts().getFirst();
        assertEquals(craft.readyAt().minus(Workshop.SPEED_UP), faster.readyAt());
        assertTrue(faster.isProtected());
        assertEquals(List.of(Workshop.SPEED_UP_PRICE), m_tokenCharges);
    }

    @Test
    void learnsWithThePlanOnlyAfterEnoughItems()
    {
        m_benches.put(m_anna.getUniqueId(), Workbench.EMPTY.start(Craft.start(SYRINGE, m_now, m_now)));
        give("plan_antidote_syringe", 2);
        Workshop workshop = workshop();
        UUID first = bench().crafts().getFirst().id();
        workshop.take(m_anna, first);

        assertEquals(CraftResult.NOT_YET_LEARNED, workshop.learn(m_anna, SYRINGE));

        m_benches.put(m_anna.getUniqueId(), bench().start(Craft.start(SYRINGE, m_now, m_now)));
        m_breakPercent = 100;
        workshop().take(m_anna, bench().crafts().getFirst().id());

        assertEquals(CraftResult.LEARNED, workshop().learn(m_anna, SYRINGE));
        assertTrue(bench().progress(SYRINGE.item()).isKnown());
        assertEquals(1, count("plan_antidote_syringe"));
        RecipeLearnedEvent learned = (RecipeLearnedEvent) m_events.events().getLast();
        assertEquals(20, learned.getExperience());
        assertEquals(CraftResult.ALREADY_KNOWN, workshop().learn(m_anna, SYRINGE));
    }

    @Test
    void addsTheSlotsOfEachManualToTheOnesOfTheRank()
    {
        allowCrafts(2);
        m_benches.put(m_anna.getUniqueId(), Workbench.EMPTY.read(Manual.APPRENTICE).read(Manual.ARTISAN));

        assertEquals(5, workshop().limitOf(m_anna));
    }

    @Test
    void neverHasMoreSlotsThanTheBench()
    {
        allowCrafts(8);
        m_benches.put(m_anna.getUniqueId(), Workbench.EMPTY.read(Manual.EXPERT));

        assertEquals(Workshop.MOST_CRAFTS, workshop().limitOf(m_anna));
    }

    @Test
    void readsAManualOnceAndUsesItUp()
    {
        give("scrap", 2);
        m_anna.getInventory().setHeldItemSlot(0);

        assertEquals(CraftResult.MANUAL_READ, workshop().read(m_anna, Manual.ARTISAN, EquipmentSlot.HAND));

        assertEquals(1, count("scrap"));
        assertEquals(3, workshop().limitOf(m_anna));
    }

    @Test
    void keepsAManualThatWasAlreadyRead()
    {
        m_benches.put(m_anna.getUniqueId(), Workbench.EMPTY.read(Manual.ARTISAN));
        give("scrap", 1);
        m_anna.getInventory().setHeldItemSlot(0);

        assertEquals(CraftResult.ALREADY_KNOWN, workshop().read(m_anna, Manual.ARTISAN, EquipmentSlot.HAND));
        assertEquals(1, count("scrap"));
    }
}
