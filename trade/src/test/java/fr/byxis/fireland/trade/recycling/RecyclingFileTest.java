package fr.byxis.fireland.trade.recycling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.items.ItemCategory;
import java.util.List;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RecyclingFileTest
{
    private RecyclingRules m_rules;

    private static RecyclingRules read(String _content) throws InvalidConfigurationException
    {
        YamlConfiguration file = new YamlConfiguration();
        file.loadFromString(_content);
        return RecyclingFile.read(file);
    }

    @BeforeEach
    void setUp() throws InvalidConfigurationException
    {
        m_rules = read("""
                categories:
                  firearm: { scrap: 2-10 }
                  attachment: { scrap: 0-3, gunpowder: 0-2 }
                armor:
                  head: { scrap: 1-5 }
                items:
                  commando_helmet: { scrap: 1-6 }
                  painkillers: { medicine: 1 }
                """);
    }

    @Test
    void givesTheYieldOfTheCategory()
    {
        assertEquals(List.of(new Yield("scrap", 2, 10)), m_rules.yieldsOf("ak47", ItemCategory.FIREARM, EquipmentSlot.HAND));
        assertEquals(List.of(new Yield("scrap", 0, 3), new Yield("gunpowder", 0, 2)),
                m_rules.yieldsOf("scope", ItemCategory.ATTACHMENT, EquipmentSlot.HAND));
    }

    @Test
    void givesTheYieldOfTheArmorByItsPlace()
    {
        assertEquals(List.of(new Yield("scrap", 1, 5)), m_rules.yieldsOf("riot_helmet", ItemCategory.ARMOR, EquipmentSlot.HEAD));
        assertTrue(m_rules.yieldsOf("riot_boots", ItemCategory.ARMOR, EquipmentSlot.FEET).isEmpty());
    }

    @Test
    void prefersTheYieldOfTheItem()
    {
        assertEquals(List.of(new Yield("scrap", 1, 6)),
                m_rules.yieldsOf("commando_helmet", ItemCategory.ARMOR, EquipmentSlot.HEAD));
        assertEquals(List.of(new Yield("medicine", 1, 1)),
                m_rules.yieldsOf("painkillers", ItemCategory.MEDICINE, EquipmentSlot.HAND));
    }

    @Test
    void givesNothingForAMaterialThatTheRecyclerGives() throws InvalidConfigurationException
    {
        RecyclingRules rules = read("categories: { medicine: { medicine: 1-3 } }");

        assertTrue(rules.yieldsOf("medicine", ItemCategory.MEDICINE, EquipmentSlot.HAND).isEmpty());
        assertEquals(List.of(new Yield("medicine", 1, 3)),
                rules.yieldsOf("painkillers", ItemCategory.MEDICINE, EquipmentSlot.HAND));
    }

    @Test
    void givesNothingForACategoryThatIsNotWritten()
    {
        assertTrue(m_rules.yieldsOf("bread", ItemCategory.FOOD, EquipmentSlot.HAND).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "categories: { weapons: { scrap: 1 } }",
        "categories: { firearm: { scrap: 5-2 } }",
        "categories: { firearm: { scrap: 0 } }",
        "categories: { firearm: { scrap: many } }",
        "armor: { hand: { scrap: 1 } }",
        "colours: {}"
    })
    void refusesAWrongYield(String _content)
    {
        assertThrows(IllegalStateException.class, () -> read(_content));
    }
}
