package fr.byxis.fireland.core.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class ItemFileTest
{
    private static final String PASS = "  pass: { category: key, material: PAPER, name: Pass";

    @TempDir
    private Path m_shipped;
    @TempDir
    private Path m_folder;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private ItemFile load(String _shipped) throws IOException
    {
        Files.writeString(m_shipped.resolve("items.yml"), _shipped);
        try (URLClassLoader resources = new URLClassLoader(new URL[] {m_shipped.toUri().toURL()}, null))
        {
            return ItemFile.load(m_folder, resources);
        }
    }

    @Test
    void readsAnItemOfFireland() throws IOException
    {
        ItemFile file = load("""
                fireland:
                  plan_colt:
                    category: plan
                    material: PAPER
                    model: 3
                    stack: 16
                    name: <red>Plan
                    lore: [<gray>First, Second]
                """);

        CustomItem plan = file.customItems().get("plan_colt");
        assertEquals(Material.PAPER, plan.material());
        assertEquals(3, plan.model());
        assertEquals(16, plan.stackSize());
        assertEquals(2, plan.lore().size());
        assertEquals(Map.of("plan_colt", ItemCategory.PLAN), file.categories());
    }

    @Test
    void letsTheResourcePackTranslateTheName() throws IOException
    {
        CustomItem pass = load("fireland: { pass: { category: key, material: PAPER, name: <red>Badge } }")
                .customItems().get("pass");

        assertEquals(Component.translatable("item.fireland.pass", "Badge", NamedTextColor.RED), pass.name());
    }

    @Test
    void usesTheStackAndTheModelOfTheMaterialByDefault() throws IOException
    {
        CustomItem pass = load("fireland:\n" + PASS + " }").customItems().get("pass");

        assertEquals(64, pass.stackSize());
        assertEquals(0, pass.model());
    }

    @Test
    void readsTheItemsOfWeaponMechanics() throws IOException
    {
        ItemFile file = load("""
                weapons:
                  colt: { category: firearm, title: Colt1911 }
                magazines:
                  magazine_colt: { category: ammunition, title: Colt1911 }
                bullets:
                  ammo_44: { category: ammunition, title: 44Magnum }
                attachments:
                  scope: { category: attachment, title: Scope }
                """);

        assertEquals(Map.of(
                "colt", new MechanicsItem(MechanicsKind.WEAPON, "Colt1911"),
                "magazine_colt", new MechanicsItem(MechanicsKind.MAGAZINE, "Colt1911"),
                "ammo_44", new MechanicsItem(MechanicsKind.BULLET, "44Magnum"),
                "scope", new MechanicsItem(MechanicsKind.ATTACHMENT, "Scope")), file.mechanicsItems());
    }

    @Test
    void keepsTheEditedItemsAndAddsTheNewOnes() throws IOException
    {
        Files.writeString(m_folder.resolve("items.yml"), "fireland:\n" + PASS + ", model: 7 }");

        ItemFile file = load("fireland:\n" + PASS + " }\n  badge: { category: key, material: PAPER, name: Badge }");

        assertEquals(Set.of("pass", "badge"), file.customItems().keySet());
        assertEquals(7, file.customItems().get("pass").model());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            fireland: { Pass: { category: key, material: PAPER, name: a } }              | Pass
            fireland: { pass: key }                                                      | pass
            fireland: { pass: { material: PAPER, name: a } }                             | category
            fireland: { pass: { category: car, material: PAPER, name: a } }              | car
            fireland: { pass: { category: key, name: a } }                               | material
            fireland: { pass: { category: key, material: PAPIER, name: a } }             | PAPIER
            fireland: { pass: { category: key, material: AIR, name: a } }                | material
            fireland: { pass: { category: key, material: WATER, name: a } }              | material
            fireland: { pass: { category: key, material: PAPER } }                       | name
            fireland: { pass: { category: key, material: PAPER, name: <red>a<blue>b } }  | color
            fireland: { pass: { category: key, material: PAPER, name: a, stack: 0 } }    | stack
            fireland: { pass: { category: key, material: PAPER, name: a, stack: 100 } }  | stack
            fireland: { pass: { category: key, material: PAPER, name: a, stack: many } } | stack
            fireland: { pass: { category: key, material: PAPER, name: a, model: -1 } }   | model
            fireland: { pass: { category: key, material: PAPER, name: a, modle: 1 } }    | modle
            fireland: { cap: { category: armor, material: IRON_HELMET, name: a, stack: 2 } } | damaged
            weapons: { colt: { category: firearm } }                                     | title
            weapons: { colt: { category: firearm, title: A }, ak: { category: firearm, title: A } } | title
            weapons: { a: { category: firearm, title: A } }, bullets: { a: { category: ammunition, title: A } } | twice
            guns: { colt: { category: firearm, title: A } }                              | guns
            weapons: none                                                                | weapons
            """)
    void refusesAMistakeAndNamesIt(String _content, String _expected)
    {
        Exception error = assertThrows(IllegalStateException.class, () -> load("{ " + _content + " }"));

        assertTrue(error.getMessage().startsWith("items.yml"), error.getMessage());
        assertTrue(error.getMessage().contains(_expected), error.getMessage());
    }
}
