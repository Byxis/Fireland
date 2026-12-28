package fr.byxis.fireland;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import fr.byxis.fireland.core.config.ConfigurationFile;
import fr.byxis.fireland.faction.FactionRules;
import fr.byxis.fireland.faction.bunker.BunkerRules;
import fr.byxis.fireland.faction.bunker.Product;
import fr.byxis.fireland.items.CustomItem;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.items.ItemFile;
import fr.byxis.fireland.items.MechanicsItem;
import fr.byxis.fireland.items.MechanicsKind;
import fr.byxis.fireland.survival.backpack.BackpackSettings;
import fr.byxis.fireland.survival.stealth.StealthSettings;
import fr.byxis.fireland.world.StashSettings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.kyori.adventure.text.TranslatableComponent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

class ShippedItemsTest
{
    private static final String PLAN = "plan_";
    private static final Path LANGUAGES = Path.of("resource-pack", "assets", "fireland", "lang");

    @TempDir
    private Path m_folder;
    private ItemFile m_items;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
        m_items = ItemFile.load(m_folder, getClass().getClassLoader());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static Map<String, String> translations(String _language) throws IOException
    {
        return new Gson().fromJson(Files.readString(LANGUAGES.resolve(_language + ".json")),
                TypeToken.getParameterized(Map.class, String.class, String.class).getType());
    }

    @Test
    void hasItemsOfEveryCategory()
    {
        for (ItemCategory category : ItemCategory.values())
        {
            assertTrue(m_items.categories().containsValue(category), category.name());
        }
    }

    @Test
    void everyPlanMakesAnItem()
    {
        Map<String, ItemCategory> categories = m_items.categories();

        List<String> orphans = categories.keySet().stream()
                .filter(id -> categories.get(id) == ItemCategory.PLAN)
                .filter(id -> !id.startsWith(PLAN) || !categories.containsKey(id.substring(PLAN.length())))
                .toList();

        assertEquals(List.of(), orphans);
    }

    @Test
    void everyBackpackHasPlaces()
    {
        BackpackSettings backpacks = BackpackSettings.from(
                ConfigurationFile.load(m_folder, "backpacks.yml", getClass().getClassLoader()));

        assertEquals(backpacks.places().keySet(), m_items.categories().entrySet().stream()
                .filter(item -> item.getValue() == ItemCategory.BACKPACK).map(Map.Entry::getKey).collect(Collectors.toSet()));
    }

    @Test
    void theStealthOnlyNamesItemsThatExist()
    {
        StealthSettings stealth = StealthSettings.from(
                ConfigurationFile.load(m_folder, "stealth.yml", getClass().getClassLoader()));
        Set<String> titles = m_items.mechanicsItems().values().stream()
                .filter(item -> item.kind() == MechanicsKind.WEAPON || item.kind() == MechanicsKind.ATTACHMENT)
                .map(MechanicsItem::title)
                .collect(Collectors.toSet());

        stealth.camouflage().items().values()
                .forEach(items -> assertTrue(m_items.categories().keySet().containsAll(items)));
        assertTrue(titles.containsAll(stealth.shot().silencers()));
    }

    @Test
    void theWeaponsBuiltSilentAreHeardFromClose()
    {
        StealthSettings stealth = StealthSettings.from(
                ConfigurationFile.load(m_folder, "stealth.yml", getClass().getClassLoader()));

        assertTrue(stealth.shot().silencers().containsAll(Set.of("ASVAL", "TACCrossbow", "VSSVintorez")));
    }

    @Test
    void theMachinesOfTheBunkersMakeItemsThatExist()
    {
        ClassLoader resources = getClass().getClassLoader();
        Map<String, ItemCategory> categories = m_items.categories();

        BunkerRules rules = BunkerRules.load(m_folder, resources, FactionRules.load(m_folder, resources),
                categories::containsKey);

        assertEquals(List.of(), rules.products().stream().map(Product::item)
                .filter(item -> !categories.containsKey(item)).toList());
    }

    @Test
    void theResourcePackHasTheSameNamesAsTheFile() throws IOException
    {
        Map<String, String> texts = translations("fr_fr");

        for (CustomItem item : m_items.customItems().values())
        {
            TranslatableComponent name = assertInstanceOf(TranslatableComponent.class, item.name());
            assertEquals(name.fallback(), texts.get(name.key()), name.key());
        }
    }

    @Test
    void theResourcePackHasTheSameTextsInEveryLanguage() throws IOException
    {
        assertEquals(translations("fr_fr").keySet(), translations("en_us").keySet());
    }

    @Test
    void theStashesOnlyHideKnownItems()
    {
        StashSettings stashes = StashSettings.load(m_folder, getClass().getClassLoader(), m_items.categories()::containsKey);

        assertEquals(ItemCategory.EQUIPMENT, m_items.categories().get(stashes.shovel()));
    }
}
