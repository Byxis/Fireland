package fr.byxis.fireland.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.item.CustomItem;
import fr.byxis.fireland.core.item.CustomItemProvider;
import fr.byxis.fireland.core.item.ItemCatalog;
import fr.byxis.fireland.core.item.ItemCategory;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class ItemMatcherTest
{
    private ItemCatalog m_catalog;
    private ItemMatcher m_matcher;

    private static CustomItem plan(String _name)
    {
        return new CustomItem(Material.PAPER, 0, 64, Component.translatable("item", _name), List.of());
    }

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
        Map<String, CustomItem> plans = Map.of("plan_p90", plan("Plan de FN P90"),
                "plan_famas", plan("Plan de Famas"), "plan_famas_2", plan("Plan de Famas"));
        m_catalog = new ItemCatalog(
                Map.of("plan_p90", ItemCategory.PLAN, "plan_famas", ItemCategory.PLAN, "plan_famas_2", ItemCategory.PLAN),
                List.of(new CustomItemProvider(plans, Logger.getLogger("test"))));
        m_matcher = new ItemMatcher(m_catalog);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static ItemStack named(Material _material, String _name, int _amount)
    {
        ItemStack item = ItemStack.of(_material, _amount);
        item.editMeta(meta -> meta.displayName(Component.text(_name)));
        return item;
    }

    private Optional<String> match(ItemStack _item)
    {
        return m_matcher.match(_item).flatMap(m_catalog::identify);
    }

    @Test
    void findsTheItemWithTheSameName()
    {
        assertEquals(Optional.of("plan_p90"), match(named(Material.PAPER, "Plan de FN P90", 1)));
    }

    @Test
    void ignoresTheSpacesTheAccentsAndTheCase()
    {
        assertEquals(Optional.of("plan_p90"), match(named(Material.PAPER, "PLAN  d\u00e9 FNP90", 1)));
    }

    @Test
    void keepsTheAmount()
    {
        assertEquals(3, m_matcher.match(named(Material.PAPER, "Plan de FN P90", 3)).orElseThrow().getAmount());
    }

    @Test
    void findsNothingForAnUnknownName()
    {
        assertEquals(Optional.empty(), match(named(Material.PAPER, "Plan de bazooka", 1)));
    }

    @Test
    void neverChoosesBetweenTwoItemsWithTheSameName()
    {
        assertEquals(Optional.empty(), match(named(Material.PAPER, "Plan de Famas", 1)));
    }

    @Test
    void findsNothingForAnotherMaterial()
    {
        assertEquals(Optional.empty(), match(named(Material.STONE, "Plan de FN P90", 1)));
    }

    @Test
    void onlyConcernsTheNamedItemsThatTheGameDoesNotRecognize()
    {
        assertEquals(true, m_matcher.isOld(named(Material.PAPER, "Plan de bazooka", 1)));
        assertEquals(false, m_matcher.isOld(ItemStack.of(Material.APPLE)));
        assertEquals(false, m_matcher.isOld(m_catalog.create("plan_p90", 1).orElseThrow()));
    }
}
