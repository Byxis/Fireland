package fr.byxis.fireland.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class ItemCatalogTest
{
    private static final Map<String, ItemCategory> CATEGORIES = Map.of(
            "plan_colt", ItemCategory.PLAN,
            "colt", ItemCategory.FIREARM,
            "magazine_colt", ItemCategory.AMMUNITION,
            "ammo_44", ItemCategory.AMMUNITION,
            "scope", ItemCategory.ATTACHMENT);
    private static final Map<String, MechanicsItem> WEAPONS = Map.of(
            "colt", new MechanicsItem(MechanicsKind.WEAPON, "Colt1911"),
            "magazine_colt", new MechanicsItem(MechanicsKind.MAGAZINE, "Colt1911"),
            "ammo_44", new MechanicsItem(MechanicsKind.BULLET, "44Magnum"),
            "scope", new MechanicsItem(MechanicsKind.ATTACHMENT, "Scope"));

    private ItemCatalog m_catalog;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
        m_catalog = catalogWith(item -> Optional.of(mechanicsItem(item)));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static ItemCatalog catalogWith(MechanicsItemFactory _factory)
    {
        CustomItem plan = new CustomItem(Material.PAPER, 0, 64, Component.text("Plan"), List.of());
        return new ItemCatalog(CATEGORIES, List.of(
                new CustomItemProvider(Map.of("plan_colt", plan), Logger.getAnonymousLogger()),
                new WeaponItemProvider(WEAPONS, _factory)));
    }

    private static ItemStack mechanicsItem(MechanicsItem _item)
    {
        String key = switch (_item.kind())
        {
            case WEAPON -> "weapon-title";
            case MAGAZINE, BULLET -> "ammo-name";
            case ATTACHMENT -> "attachment-title";
        };
        ItemStack item = ItemStack.of(Material.WHEAT_SEEDS);
        item.editMeta(meta ->
        {
            meta.getPersistentDataContainer().set(new NamespacedKey("weaponmechanics", key),
                    PersistentDataType.STRING, _item.title());
            if (_item.kind() == MechanicsKind.MAGAZINE)
            {
                meta.getPersistentDataContainer().set(new NamespacedKey("weaponmechanics", "ammo-magazine"),
                        PersistentDataType.INTEGER, 1);
            }
        });
        return item;
    }

    @Test
    void recognizesEveryItemItCreates()
    {
        for (String id : CATEGORIES.keySet())
        {
            assertEquals(Optional.of(id), m_catalog.identify(m_catalog.create(id, 1).orElseThrow()));
        }
    }

    @Test
    void createsTheWantedAmount()
    {
        assertEquals(100, m_catalog.create("ammo_44", 100).orElseThrow().getAmount());
    }

    @Test
    void refusesAnAmountThatIsNotPositive()
    {
        assertThrows(IllegalArgumentException.class, () -> m_catalog.create("colt", 0));
    }

    @Test
    void refusesAnUnknownIdentifier()
    {
        assertFalse(m_catalog.contains("car"));
        assertThrows(IllegalArgumentException.class, () -> m_catalog.create("car", 1));
        assertThrows(IllegalArgumentException.class, () -> m_catalog.categoryOf("car"));
    }

    @Test
    void knowsTheCategoryOfAnItem()
    {
        assertTrue(m_catalog.contains("scope"));
        assertEquals(ItemCategory.ATTACHMENT, m_catalog.categoryOf("scope"));
        assertEquals(CATEGORIES.keySet(), m_catalog.ids());
    }

    @Test
    void doesNotRecognizeAnOrdinaryObject()
    {
        ItemStack unknownWeapon = mechanicsItem(new MechanicsItem(MechanicsKind.WEAPON, "Bazooka"));

        assertEquals(Optional.empty(), m_catalog.identify(ItemStack.of(Material.PAPER)));
        assertEquals(Optional.empty(), m_catalog.identify(unknownWeapon));
    }

    @Test
    void acceptsAnEmptySlot()
    {
        assertEquals(Optional.empty(), m_catalog.identify(null));
        assertEquals(Optional.empty(), m_catalog.identify(ItemStack.empty()));
    }

    @Test
    void findsNothingBrokenWhenEverySourceWorks()
    {
        assertEquals(List.of(), m_catalog.findBroken());
    }

    @Test
    void findsTheItemsThatItCannotRecognize()
    {
        ItemCatalog catalog = catalogWith(item -> Optional.of(
                item.title().equals("Scope") ? ItemStack.of(Material.PAPER) : mechanicsItem(item)));

        assertEquals(List.of("scope"), catalog.findBroken());
    }

    @Test
    void keepsItsOwnItemsWithoutWeaponMechanics()
    {
        ItemCatalog catalog = catalogWith(item -> Optional.empty());

        assertTrue(catalog.create("plan_colt", 1).isPresent());
        assertEquals(Optional.empty(), catalog.create("colt", 1));
        assertEquals(List.of("ammo_44", "colt", "magazine_colt", "scope"), catalog.findBroken());
    }

    @Test
    void createsNothingWhenWeaponMechanicsIsNotInstalled()
    {
        WeaponMechanicsFactory factory = new WeaponMechanicsFactory(
                MockBukkit.getMock().getPluginManager(), Logger.getLogger("test"));

        WEAPONS.values().forEach(item -> assertEquals(Optional.empty(), factory.create(item)));
    }
}
