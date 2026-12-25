package fr.byxis.fireland.world.door;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.items.ItemProvider;
import fr.byxis.fireland.world.ClickPause;
import fr.byxis.fireland.world.DoorSettings;
import fr.byxis.fireland.world.TestLinks;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Door;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

class ReaderListenerTest
{
    private static final Material HAND_READER = Material.DEAD_HORN_CORAL_WALL_FAN;
    private static final Material BLUE_READER = Material.DEAD_BRAIN_CORAL_WALL_FAN;
    private static final Material GREEN_READER = Material.DEAD_TUBE_CORAL_WALL_FAN;
    private static final Map<Material, String> PASSES = Map.of(Material.MUSIC_DISC_CAT, "green_pass",
            Material.MUSIC_DISC_WAIT, "blue_pass");
    private static final DoorSettings SETTINGS = new DoorSettings(Set.of("world"), Map.of(
            GREEN_READER, new Reader(Optional.of(new Pass("green_pass", "passv")), 10),
            BLUE_READER, new Reader(Optional.of(new Pass("blue_pass", TestLinks.SHOP)), 10),
            HAND_READER, new Reader(Optional.empty(), 2)));

    private final TestLinks m_links = new TestLinks();
    private final List<LogRecord> m_log = new ArrayList<>();
    private ServerMock m_server;
    private PluginMock m_plugin;
    private PlayerMock m_player;
    private Block m_reader;
    private Block m_door;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_plugin = MockBukkit.createMockPlugin();
        m_reader = m_server.addSimpleWorld("world").getBlockAt(0, 70, 1);
        m_reader.getRelative(BlockFace.NORTH).setType(Material.STONE);
        m_door = TestDoors.build(m_reader.getRelative(1, 0, -1), BlockFace.NORTH, Door.Hinge.LEFT);
        m_player = m_server.addPlayer();
        Messages messages = TestMessages.create();
        ItemCatalog items = new ItemCatalog(Map.of("green_pass", ItemCategory.KEY, "blue_pass", ItemCategory.KEY),
                List.of(new Passes()));
        m_server.getPluginManager().registerEvents(new ReaderListener(m_plugin, SETTINGS,
                new DoorAccess(SETTINGS, items, m_links.create(m_plugin, messages), messages), new Doors(m_plugin)), m_plugin);
        m_plugin.getLogger().setUseParentHandlers(false);
        m_plugin.getLogger().addHandler(new Recorder());
        messages();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void click(Material _reader, Material _held)
    {
        m_reader.setType(_reader);
        ItemStack item = _held == Material.AIR ? null : new ItemStack(_held);
        m_server.getPluginManager().callEvent(new PlayerInteractEvent(m_player, Action.RIGHT_CLICK_BLOCK, item, m_reader,
                BlockFace.SOUTH, EquipmentSlot.HAND));
    }

    private boolean opens()
    {
        m_server.getScheduler().performTicks(Doors.OPENING_TICKS);
        return TestDoors.isOpen(m_door);
    }

    private List<String> messages()
    {
        List<String> texts = new ArrayList<>();
        for (Component text = m_player.nextComponentMessage(); text != null; text = m_player.nextComponentMessage())
        {
            texts.add(PlainTextComponentSerializer.plainText().serialize(text).replace("prefix", ""));
        }
        return texts;
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            DEAD_TUBE_CORAL_WALL_FAN,  MUSIC_DISC_CAT,  0
            DEAD_BRAIN_CORAL_WALL_FAN, MUSIC_DISC_WAIT, 25
            DEAD_HORN_CORAL_WALL_FAN,  AIR,             0
            """)
    void opensWithWhatTheReaderAsksFor(Material _reader, Material _held, int _level)
    {
        m_links.setLevel(_level);

        click(_reader, _held);

        assertTrue(opens());
        assertEquals(List.of(), messages());
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            DEAD_BRAIN_CORAL_WALL_FAN, MUSIC_DISC_WAIT,  24, door.level
            DEAD_BRAIN_CORAL_WALL_FAN, MUSIC_DISC_CAT,   25, door.wrong-pass
            DEAD_BRAIN_CORAL_WALL_FAN, MUSIC_DISC_CHIRP, 25, door.pass-needed
            DEAD_BRAIN_CORAL_WALL_FAN, AIR,              25, door.pass-needed
            DEAD_HORN_CORAL_WALL_FAN,  STONE,            0,  door.hand-needed
            """)
    void refusesTheRestAndSaysWhy(Material _reader, Material _held, int _level, String _message)
    {
        m_links.setLevel(_level);

        click(_reader, _held);

        assertFalse(opens());
        assertEquals(List.of(_message), messages());
    }

    @Test
    void aHandReaderRefusesAPlayerInCombat()
    {
        m_links.fight(m_player);

        click(HAND_READER, Material.AIR);

        assertFalse(opens());
        assertEquals(List.of("door.in-combat"), messages());
    }

    @Test
    void aHandReaderRefusesAnInfectedPlayer()
    {
        m_links.infect(m_player);

        click(HAND_READER, Material.AIR);

        assertFalse(opens());
        assertEquals(List.of("door.infected"), messages());
    }

    @Test
    void aPassOpensForAPlayerInCombat()
    {
        m_links.fight(m_player);

        click(GREEN_READER, Material.MUSIC_DISC_CAT);

        assertTrue(opens());
    }

    @Test
    void aPressedButtonAnswersOnceASecond()
    {
        click(GREEN_READER, Material.AIR);
        click(GREEN_READER, Material.AIR);
        assertEquals(List.of("door.pass-needed"), messages());

        m_server.getScheduler().performTicks(ClickPause.TICKS);
        click(GREEN_READER, Material.AIR);
        assertEquals(List.of("door.pass-needed"), messages());
    }

    @Test
    void theOtherBlocksDoNotStopTheReader()
    {
        click(Material.STONE, Material.AIR);
        click(HAND_READER, Material.AIR);

        assertTrue(opens());
    }

    @Test
    void theReadersOfTheOtherWorldsDoNothing()
    {
        m_reader = m_server.addSimpleWorld("bunker").getBlockAt(0, 70, 1);

        click(BLUE_READER, Material.AIR);

        assertEquals(List.of(), messages());
    }

    @Test
    void theLogGivesThePositionOfAReaderWithoutDoorOnce()
    {
        m_door.setType(Material.AIR);

        click(HAND_READER, Material.AIR);
        m_server.getScheduler().performTicks(ClickPause.TICKS);
        click(HAND_READER, Material.AIR);

        assertEquals(1, m_log.size());
        assertEquals(List.of("world", "0", "70", "1"), List.of(m_log.getFirst().getParameters()));
        assertEquals(List.of(), messages());
    }

    private final class Recorder extends Handler
    {
        @Override
        public void publish(LogRecord _record)
        {
            m_log.add(_record);
        }

        @Override
        public void flush()
        {
        }

        @Override
        public void close()
        {
        }
    }

    private static final class Passes implements ItemProvider
    {
        @Override
        public Optional<ItemStack> create(String _id)
        {
            return PASSES.entrySet().stream().filter(entry -> entry.getValue().equals(_id))
                    .map(entry -> new ItemStack(entry.getKey())).findFirst();
        }

        @Override
        public Optional<String> identify(ItemStack _item)
        {
            return Optional.ofNullable(PASSES.get(_item.getType()));
        }
    }
}
