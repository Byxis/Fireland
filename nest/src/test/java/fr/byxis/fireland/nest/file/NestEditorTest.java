package fr.byxis.fireland.nest.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.definition.Wave;
import fr.byxis.fireland.nest.definition.WaveAction;
import fr.byxis.fireland.nest.file.NestEditor.NewWave;
import io.papermc.paper.math.Position;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

class NestEditorTest
{
    private static final String WORLD = "world";
    private static final String CONTENT = """
            # The first nest of the players
            name:
              fr: Crypte
              en: Crypt
            icon: SKELETON_SKULL
            rating: 6
            open: false
            rewards: { tokens: 4 }
            places: { hall: 1 2 3, entrance: { world: world, at: 4 5 6 } }
            signals: { reset: 1 1 1, start: 2 2 2 }
            waves: { crypt1: { monster: Infecte, amount: 1, at: 1 2 3 } }
            """;

    @TempDir
    private Path m_folder;
    private Nests m_nests;
    private NestEditor m_editor;

    @BeforeEach
    void setUp() throws IOException
    {
        MockBukkit.mock();
        Files.writeString(m_folder.resolve("crypte.yml"), CONTENT);
        NestFiles files = new NestFiles(m_folder, new NestReader(item -> true, monster -> true));
        m_nests = new Nests(files, Logger.getLogger("test"));
        m_editor = new NestEditor(files, m_nests);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private Nest crypt()
    {
        return m_nests.find("crypte").orElseThrow();
    }

    @Test
    void aChangeIsUsedAtOnceAndKeepsTheRestOfTheFile() throws IOException
    {
        m_editor.setOpen("crypte", true);

        assertTrue(crypt().isOpen());
        assertEquals(6, crypt().rating());
        assertTrue(Files.readString(m_folder.resolve("crypte.yml")).startsWith("# The first nest of the players"));
    }

    @Test
    void movesAPlaceAndTheWorldOfTheEntrance() throws IOException
    {
        m_editor.move("crypte", NestPlace.HUB, Position.fine(10.5, 64, -3.25), WORLD);
        m_editor.move("crypte", NestPlace.ENTRY, Position.fine(7, 70, 7), "newmap");
        m_editor.move("crypte", NestPlace.START, Position.fine(-0.5, 64.9, 3), WORLD);

        assertEquals(Position.fine(10.5, 64, -3.25), crypt().hall());
        assertEquals("newmap", crypt().entrance().world());
        assertEquals(Position.fine(7, 70, 7), crypt().entrance().at());
        assertEquals(Position.block(-1, 64, 3), crypt().signals().start());
    }

    @Test
    void theNestWaitsForItsThreeDifficulties() throws IOException
    {
        m_editor.move("crypte", NestPlace.DIFFICULTY_2, Position.fine(2, 2, 2), WORLD);
        m_editor.move("crypte", NestPlace.DIFFICULTY_1, Position.fine(1, 1, 1), WORLD);

        assertTrue(m_nests.find("crypte").isEmpty());

        m_editor.move("crypte", NestPlace.DIFFICULTY_3, Position.fine(3, 3, 3), WORLD);

        assertEquals(List.of(Position.block(1, 1, 1), Position.block(2, 2, 2), Position.block(3, 3, 3)),
                crypt().signals().difficulties());
    }

    @Test
    void createsReplacesAndRemovesAWave() throws IOException
    {
        m_editor.putWave("crypte", "crypt2", new NewWave("Blinde", 5, 3, 0.5, true, Position.fine(1.23456, 2, 3), "say Hi"));
        m_editor.putWave("crypte", "crypt1", new NewWave("Infecte", 8, 0, 1, false, Position.fine(1, 2, 3), null));

        assertEquals(new Wave("Blinde", 5, true, Position.fine(1.2, 2, 3), 3, 0.5, 1,
                List.of(new WaveAction.Command("say Hi"))), crypt().waves().get("crypt2"));
        assertEquals(8, crypt().waves().get("crypt1").amount());
        assertTrue(m_editor.removeWave("crypte", "crypt2"));
        assertFalse(m_editor.removeWave("crypte", "crypt2"));
        assertEquals(1, crypt().waves().size());
    }

    @Test
    void aNewNestStaysClosedAndTellsWhatIsMissing() throws IOException
    {
        m_editor.create("cave");

        assertTrue(m_nests.find("cave").isEmpty());
        assertFalse(m_nests.readings().get("cave").mistakes().isEmpty());

        m_editor.remove("cave");

        assertFalse(m_nests.readings().containsKey("cave"));
        assertFalse(Files.exists(m_folder.resolve("cave.yml")));
    }

    @Test
    void neverOverwritesAFileThatIsNotValid() throws IOException
    {
        Files.writeString(m_folder.resolve("crypte.yml"), "name: [");

        assertThrows(IOException.class, () -> m_editor.setOpen("crypte", true));
        assertEquals("name: [", Files.readString(m_folder.resolve("crypte.yml")));
    }
}
