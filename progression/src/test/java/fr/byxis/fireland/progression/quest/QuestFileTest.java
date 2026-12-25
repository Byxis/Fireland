package fr.byxis.fireland.progression.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.core.config.ShippedFiles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class QuestFileTest
{
    private static final String VALID = """
            bonus: { money: 200, tokens: 1 }
            quests:
              kill: { objective: kill, type: Infecte, amount: 20, money: 100, next: block }
              block: { objective: block, material: CHEST, amount: 40, tokens: 2 }
              place: { objective: place, world: world, x: -1, y: 2, z: 3 }
              region: { objective: region, region: labo }
              craft: { objective: craft, amount: 5 }
              buy: { objective: buy, amount: 500 }
              sell: { objective: sell, amount: 600 }
            """;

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

    private QuestFile load(String _content) throws IOException
    {
        return ShippedFiles.read(m_folder, "quests.yml", _content, QuestFile::load);
    }

    @Test
    void readsEachKindOfQuest() throws IOException
    {
        QuestBook book = load(VALID).book();

        assertEquals(new Quest("kill", new KillObjective("Infecte", 20), 100, 0, "block"), book.get("kill"));
        assertEquals(new Quest("block", new BlockObjective(Material.CHEST, 40), 0, 2, null), book.get("block"));
        assertEquals(new PlaceObjective(new BlockPlace("world", -1, 2, 3)), book.get("place").objective());
        assertEquals(new RegionObjective("labo"), book.get("region").objective());
        assertEquals(new CraftObjective(5), book.get("craft").objective());
        assertEquals(new BuyObjective(500), book.get("buy").objective());
        assertEquals(new SellObjective(600), book.get("sell").objective());
    }

    @Test
    void readsTheBonus() throws IOException
    {
        assertEquals(new QuestBonus(200, 1), load(VALID).bonus());
    }

    @Test
    void aQuestRemovedByTheAdministratorsDoesNotComeBack() throws IOException
    {
        Path server = Files.createDirectories(m_folder.resolve("server"));
        Files.writeString(server.resolve("quests.yml"), VALID.replace(", next: block", "")
                .replace("  block: { objective: block, material: CHEST, amount: 40, tokens: 2 }\n", ""));

        assertEquals(Set.of("kill", "place", "region", "craft", "buy", "sell"), load(VALID).book().ids());
    }

    @Test
    void theShippedFileIsValid()
    {
        QuestBook book = QuestFile.load(m_folder, getClass().getClassLoader()).book();

        assertEquals("radio-3", book.get("radio-2").next());
        assertEquals("massacre-2", book.get("massacre-1").next());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            objective: craft   | objective: dance  | quests.craft.objective
            objective: craft,  | ''                | quests.craft.objective
            type: Infecte      | typ: Infecte      | quests.kill.typ
            type: Infecte,     | ''                | quests.kill.type
            material: CHEST    | material: CHESS   | quests.block.material
            material: CHEST    | material: STICK   | quests.block.material
            amount: 5 }        | amount: 0 }       | quests.craft.amount
            amount: 5 }        | amount: 5, x: 1 } | quests.craft.x
            money: 100         | money: -1         | quests.kill.money
            region: labo       | region: ''        | quests.region.region
            next: block        | next: nothing     | quests
            bonus:             | bonuses:          | bonuses
            """)
    void refusesAMistakeAndNamesIt(String _right, String _wrong, String _expected)
    {
        Exception error = assertThrows(IllegalStateException.class, () -> load(VALID.replace(_right, _wrong)));

        assertTrue(error.getMessage().startsWith("quests.yml: " + _expected), error.getMessage());
    }
}
