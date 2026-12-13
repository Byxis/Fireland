package fr.byxis.fireland.core.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class CustomItemProviderTest
{
    private static final CustomItem PLAN = new CustomItem(Material.PAPER, 3, 16, Component.text("Plan"),
            List.of(Component.text("A line")));
    private static final CustomItem HELMET = new CustomItem(Material.GOLDEN_HELMET, 0, 1, Component.text("Helmet"),
            List.of());

    private final List<String> m_warnings = new ArrayList<>();
    private CustomItemProvider m_provider;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
        m_provider = providerOf(Map.of("plan_colt", PLAN, "helmet", HELMET));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private CustomItemProvider providerOf(Map<String, CustomItem> _items)
    {
        Logger logger = Logger.getAnonymousLogger();
        logger.setFilter(record -> !m_warnings.add(record.getMessage()));
        return new CustomItemProvider(_items, logger);
    }

    private ItemStack create(String _id)
    {
        return m_provider.create(_id).orElseThrow();
    }

    @Test
    void createsTheItemAsDescribed()
    {
        ItemStack plan = create("plan_colt");
        ItemMeta meta = plan.getItemMeta();

        assertEquals(Material.PAPER, plan.getType());
        assertEquals(16, plan.getMaxStackSize());
        assertEquals(3, meta.getCustomModelData());
        assertEquals(Component.text("Plan").decoration(TextDecoration.ITALIC, false), meta.displayName());
        assertEquals(1, meta.lore().size());
    }

    @Test
    void createsItemsThatStackTogether()
    {
        assertTrue(create("plan_colt").isSimilar(create("plan_colt")));
    }

    @Test
    void doesNotCreateAnUnknownItem()
    {
        assertEquals(Optional.empty(), m_provider.create("car"));
    }

    @Test
    void recognizesARenamedItem()
    {
        ItemStack plan = create("plan_colt");
        plan.editMeta(meta -> meta.displayName(Component.text("My plan")));

        assertEquals(Optional.of("plan_colt"), m_provider.identify(plan));
    }

    @Test
    void recognizesADamagedItem()
    {
        ItemStack helmet = create("helmet");
        helmet.editMeta(Damageable.class, meta -> meta.setDamage(10));

        assertEquals(Optional.of("helmet"), m_provider.identify(helmet));
    }

    @Test
    void recognizesAStack()
    {
        assertEquals(Optional.of("plan_colt"), m_provider.identify(create("plan_colt").asQuantity(12)));
    }

    @Test
    void isNotFooledByAnImitation()
    {
        ItemStack imitation = ItemStack.of(Material.PAPER);
        imitation.editMeta(meta ->
        {
            meta.displayName(Component.text("Plan").decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(Component.text("A line")));
            meta.setCustomModelData(3);
        });

        assertEquals(Optional.empty(), m_provider.identify(imitation));
        assertTrue(m_warnings.isEmpty());
    }

    @Test
    void forgetsARemovedItemAndSaysItOnce()
    {
        ItemStack helmet = create("helmet");
        CustomItemProvider withoutHelmet = providerOf(Map.of("plan_colt", PLAN));

        assertEquals(Optional.empty(), withoutHelmet.identify(helmet));
        assertEquals(Optional.empty(), withoutHelmet.identify(helmet));
        assertEquals(1, m_warnings.size());
        assertTrue(m_warnings.getFirst().contains("helmet"));
    }
}
