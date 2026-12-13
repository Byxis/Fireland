package fr.byxis.fireland.items.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.items.CustomItem;
import fr.byxis.fireland.items.CustomItemProvider;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class LootConverterTest
{
    private static final String OLD_PLAN = "Plan de FNP90";
    private static final String UNKNOWN = "Plan de bazooka";

    private ItemCatalog m_catalog;

    private static final class FakeTable implements LootTable
    {
        private final List<FakeSlot> m_slots;
        private int m_saves;

        private FakeTable(ItemStack... _items)
        {
            this.m_slots = Stream.of(_items).map(FakeSlot::new).toList();
        }

        @Override
        public Stream<LootSlot> slots()
        {
            return m_slots.stream().map(slot -> slot);
        }

        @Override
        public void save()
        {
            m_saves++;
        }
    }

    private static final class FakeSlot implements LootSlot
    {
        private ItemStack m_item;

        private FakeSlot(ItemStack _item)
        {
            this.m_item = _item;
        }

        @Override
        public ItemStack item()
        {
            return m_item;
        }

        @Override
        public void replace(ItemStack _item)
        {
            this.m_item = _item;
        }
    }

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
        CustomItem plan = new CustomItem(Material.PAPER, 0, 64,
                Component.translatable("item", "Plan de FN P90"), List.of());
        m_catalog = new ItemCatalog(Map.of("plan_p90", ItemCategory.PLAN),
                List.of(new CustomItemProvider(Map.of("plan_p90", plan), Logger.getLogger("test"))));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static ItemStack named(String _name, int _amount)
    {
        ItemStack item = ItemStack.of(Material.PAPER, _amount);
        item.editMeta(meta -> meta.displayName(Component.text(_name)));
        return item;
    }

    private LootConversion convert(LootTable... _tables)
    {
        return new LootConverter(new ItemMatcher(m_catalog)).convert(List.of(_tables));
    }

    @Test
    void replacesTheOldItemsAndSavesTheirTable()
    {
        FakeTable table = new FakeTable(named(OLD_PLAN, 3), named(OLD_PLAN, 1));

        assertEquals(new LootConversion(2, 1, List.of()), convert(table));

        ItemStack converted = table.m_slots.getFirst().item();
        assertEquals(Optional.of("plan_p90"), m_catalog.identify(converted));
        assertEquals(3, converted.getAmount());
        assertEquals(1, table.m_saves);
    }

    @Test
    void neverWritesATableWithoutChange()
    {
        ItemStack apple = ItemStack.of(Material.APPLE);
        ItemStack unknown = named(UNKNOWN, 1);
        FakeTable table = new FakeTable(apple.clone(), unknown.clone());

        assertEquals(new LootConversion(0, 0, List.of(UNKNOWN)), convert(table));

        assertEquals(List.of(apple, unknown), table.m_slots.stream().map(FakeSlot::item).toList());
        assertEquals(0, table.m_saves);
    }

    @Test
    void keepsTheOtherItemsOfATable()
    {
        ItemStack apple = ItemStack.of(Material.APPLE, 5);
        FakeTable table = new FakeTable(apple.clone(), named(OLD_PLAN, 1));

        convert(table);

        assertEquals(apple, table.m_slots.getFirst().item());
    }

    @Test
    void namesEachUnknownItemOnce()
    {
        assertEquals(List.of("Hache", UNKNOWN),
                convert(new FakeTable(named(UNKNOWN, 1)), new FakeTable(named(UNKNOWN, 1), named("Hache", 1))).unknown());
    }

    @Test
    void changesNothingTheSecondTime()
    {
        FakeTable table = new FakeTable(named(OLD_PLAN, 1));
        convert(table);

        assertEquals(new LootConversion(0, 0, List.of()), convert(table));
        assertEquals(1, table.m_saves);
    }
}
