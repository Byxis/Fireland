package fr.byxis.fireland.hub.moderation.sheet;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.place.Place;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

class AwayInventoryTest
{
    private static final UUID PLAYER = new UUID(0, 1);

    private final List<AwayPlayer> m_answers = new ArrayList<>();
    private final List<SheetMessage> m_failures = new ArrayList<>();
    @TempDir
    private Path m_folder;
    private AwayInventory m_away;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
        Logger logger = Logger.getAnonymousLogger();
        logger.setLevel(Level.OFF);
        m_away = new AwayInventory(m_folder, ItemDecoder::decode, Runnable::run, Runnable::run, logger);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void read()
    {
        m_away.read(PLAYER, m_answers::add, m_failures::add);
    }

    @Test
    void readsTheItemsTheHealthAndThePlace()
    {
        PlayerFile.write(m_folder, PLAYER);

        read();

        AwayPlayer player = m_answers.getFirst();
        assertEquals(SheetLayout.INVENTORY_SIZE, player.items().size());
        assertEquals(Material.DIAMOND, player.items().getFirst().getType());
        assertEquals(Material.IRON_HELMET, player.items().get(39).getType());
        assertTrue(player.items().get(2).isEmpty());
        assertEquals(List.of(), player.held());
        assertEquals(12.5, player.health());
        assertEquals(new Place("minecraft:overworld", 1, 64, -3, 90, 45), player.place());
    }

    @Test
    void readsWhatThePlayerHeldWhenTheyLeft()
    {
        ItemStack emeralds = ItemStack.of(Material.EMERALD, 2);
        PlayerFile.writeHolding(m_folder, PLAYER, emeralds);

        read();

        assertEquals(List.of(emeralds), m_answers.getFirst().held());
    }

    @Test
    void anUnknownItemDoesNotHideTheOthers()
    {
        PlayerFile.write(m_folder, PLAYER);

        read();

        assertEquals(Set.of(1), m_answers.getFirst().unreadable());
    }

    @Test
    void neverChangesTheFile() throws IOException
    {
        PlayerFile.write(m_folder, PLAYER);
        byte[] before = Files.readAllBytes(m_folder.resolve(PLAYER + ".dat"));

        read();

        assertArrayEquals(before, Files.readAllBytes(m_folder.resolve(PLAYER + ".dat")));
    }

    @Test
    void tellsThatThereIsNoFile()
    {
        read();

        assertEquals(List.of(SheetMessage.NO_FILE), m_failures);
    }

    @Test
    void tellsThatTheFileIsBroken() throws IOException
    {
        Files.writeString(m_folder.resolve(PLAYER + ".dat"), "broken");

        read();

        assertEquals(List.of(SheetMessage.BROKEN_FILE), m_failures);
        assertTrue(m_answers.isEmpty());
    }
}
