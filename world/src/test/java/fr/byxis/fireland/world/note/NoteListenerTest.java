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
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class NoteListenerTest
{
    private static final Note NOTE = new Note("Bonjour", "Hello");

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
        m_notes.write(m_place, NOTE, () ->
        {
        }, () ->
        {
            throw new IllegalStateException("Not saved");
        });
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
}
