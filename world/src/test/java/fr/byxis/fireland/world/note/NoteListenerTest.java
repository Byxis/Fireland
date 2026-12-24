package fr.byxis.fireland.world.note;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.Languages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.RepositoryException;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.world.ReaderPlayer;
import fr.byxis.fireland.world.WorldPermission;
import fr.byxis.fireland.world.WorldSchema;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class NoteListenerTest
{
    private static final Note NOTE = new Note("Bonjour", "Hello", "plant-1");

    private final List<NotePlace> m_edited = new ArrayList<>();
    private final Languages m_languages = new Languages();
    private ServerMock m_server;
    private Plugin m_plugin;
    private PlayerMock m_player;
    private Block m_block;
    private NotePlace m_place;
    private Database m_database;
    private Notes m_notes;
    private NoteListener m_listener;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = MockBukkit.mock();
        m_plugin = MockBukkit.createMockPlugin();
        m_player = new ReaderPlayer(m_server);
        m_server.addPlayer(m_player);
        m_block = m_player.getWorld().getBlockAt(3, 70, 4);
        m_block.setType(Material.SMALL_AMETHYST_BUD);
        m_place = NotePlace.of(m_block).orElseThrow();
        m_database = TestDatabase.create();
        Logger logger = Logger.getLogger("test");
        logger.setLevel(Level.OFF);
        WorldSchema.migrate(new MigrationRunner(m_database, logger));
        m_notes = new Notes(new NoteRepository(m_database), new Background(Runnable::run, Runnable::run, logger));
        m_listener = new NoteListener(m_notes, (player, place) -> m_edited.add(place),
                TestMessages.create(m_languages));
        m_server.getPluginManager().registerEvents(m_listener, m_plugin);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
        MockBukkit.unmock();
    }

    private void write()
    {
        write(m_place, NOTE);
    }

    private void write(NotePlace _place, Note _note)
    {
        m_notes.write(_place, _note, () ->
        {
        }, () ->
        {
            throw new IllegalStateException("Not saved");
        });
    }

    private List<String> namesReadAfterAClick()
    {
        List<String> names = new ArrayList<>();
        m_server.getPluginManager().registerEvents(new Listener()
        {
            @EventHandler
            public void onRead(NoteReadEvent _event)
            {
                names.add(_event.getPlayer().getName() + " " + _event.getNote());
            }
        }, m_plugin);
        m_server.getPluginManager().callEvent(new PlayerInteractEvent(m_player, Action.RIGHT_CLICK_BLOCK, null, m_block,
                BlockFace.UP, EquipmentSlot.HAND));
        return names;
    }

    private void place()
    {
        m_server.getPluginManager().callEvent(new BlockPlaceEvent(m_block, m_block.getState(),
                m_block.getRelative(0, -1, 0), new ItemStack(Material.SMALL_AMETHYST_BUD), m_player, true,
                EquipmentSlot.HAND));
    }

    private boolean breakBlock()
    {
        BlockBreakEvent event = new BlockBreakEvent(m_block, m_player);
        m_server.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    @Test
    void aReaderSeesTheTextInTheirLanguage()
    {
        m_player.setLocale(Locale.FRENCH);
        assertEquals(List.of(Component.text("Bonjour")), m_listener.pagesFor(m_player, NOTE));

        m_player.setLocale(Locale.GERMAN);
        assertEquals(List.of(Component.text("Hello")), m_listener.pagesFor(m_player, NOTE));
    }

    @Test
    void aReaderSeesTheTextInTheLanguageTheyChose()
    {
        m_player.setLocale(Locale.FRENCH);
        m_languages.follow(player -> Optional.of(Language.ENGLISH));

        assertEquals(List.of(Component.text("Hello")), m_listener.pagesFor(m_player, NOTE));
    }

    @Test
    void aNoteWithoutATextSaysIt()
    {
        assertEquals(List.of(Component.text("note.unreadable")), m_listener.pagesFor(m_player, Note.EMPTY));
    }

    @Test
    void theWindowOpensOnlyForTheStaffWhoPlacesANote()
    {
        place();
        assertEquals(List.of(), m_edited);

        m_player.addAttachment(m_plugin, WorldPermission.NOTE_EDIT.path(), true);
        place();
        assertEquals(List.of(m_place), m_edited);
    }

    @Test
    void aPlayerCannotBreakANote()
    {
        write();
        for (GameMode mode : List.of(GameMode.SURVIVAL, GameMode.ADVENTURE))
        {
            m_player.setGameMode(mode);
            assertFalse(breakBlock());
        }

        assertEquals(NOTE, m_notes.at(m_place));
    }

    @Test
    void aNoteBrokenByTheStaffLosesItsText()
    {
        write();
        m_player.setGameMode(GameMode.CREATIVE);

        assertTrue(breakBlock());
        assertEquals(Note.EMPTY, m_notes.at(m_place));
    }

    @Test
    void theOtherBlocksBreak()
    {
        m_block.setType(Material.STONE);
        m_player.setGameMode(GameMode.SURVIVAL);

        assertTrue(breakBlock());
    }

    @Test
    void theNotesComeBackAfterARestart()
    {
        write();
        Notes restarted = new Notes(new NoteRepository(m_database),
                new Background(Runnable::run, Runnable::run, Logger.getLogger("test")));

        restarted.load();

        assertEquals(NOTE, restarted.at(m_place));
    }

    @Test
    void theOldTextStaysWhenTheDatabaseDoesNotAnswer()
    {
        write();
        List<String> answers = new ArrayList<>();
        NoteRepository broken = new NoteRepository(m_database)
        {
            @Override
            public void save(NotePlace _place, Note _note)
            {
                throw new RepositoryException("No answer", new SQLException());
            }
        };
        Logger logger = Logger.getLogger("test");
        Notes notes = new Notes(broken, new Background(Runnable::run, Runnable::run, logger));
        notes.load();

        notes.write(m_place, Note.EMPTY, () -> answers.add("saved"), () -> answers.add("failed"));

        assertEquals(List.of("failed"), answers);
        assertEquals(NOTE, notes.at(m_place));
    }

    @Test
    void readingANamedNoteIsAnnounced()
    {
        write();

        assertEquals(List.of(m_player.getName() + " plant-1"), namesReadAfterAClick());
    }

    @ParameterizedTest
    @CsvSource({"Bonjour,''", "'',plant-1"})
    void aNoteWithoutANameOrATextIsNotAnnounced(String _text, String _name)
    {
        write(m_place, new Note(_text, "", _name));

        assertEquals(List.of(), namesReadAfterAClick());
    }

    @Test
    void aNoteIsFoundByItsName()
    {
        NotePlace copy = new NotePlace("a-world-before", 0, 0, 0);
        write();
        assertEquals(Optional.of(NOTE), m_notes.named("plant-1"));

        Note otherText = new Note("Autre", "", "plant-1");
        write(copy, otherText);
        assertEquals(Optional.of(otherText), m_notes.named("plant-1"));
        assertEquals(Optional.empty(), m_notes.named("plant-2"));
        assertEquals(Optional.empty(), m_notes.named(""));
    }
}
