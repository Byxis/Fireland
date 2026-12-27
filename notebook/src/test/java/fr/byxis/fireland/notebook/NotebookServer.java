package fr.byxis.fireland.notebook;

import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.core.config.ShippedFiles;
import fr.byxis.fireland.core.event.RecordingEventPublisher;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.core.session.SessionListener;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.nest.NestStatus;
import fr.byxis.fireland.notebook.book.NotebookBook;
import fr.byxis.fireland.notebook.book.NotebookOpener;
import fr.byxis.fireland.notebook.page.NotebookFile;
import fr.byxis.fireland.notebook.page.PageTexts;
import fr.byxis.fireland.notebook.page.Pages;
import fr.byxis.fireland.notebook.player.ProgressRepository;
import fr.byxis.fireland.world.WorldSchema;
import fr.byxis.fireland.world.note.Note;
import fr.byxis.fireland.world.note.NotePlace;
import fr.byxis.fireland.world.note.NoteRepository;
import fr.byxis.fireland.world.note.Notes;
import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.plugin.Plugin;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.jetbrains.annotations.Nullable;

/**
 * Give the tests a server with one player and a small notebook. This class contains no test.
 */
public final class NotebookServer implements AutoCloseable
{
    private static final String PAGES = """
            guide: { infection: { caught: { effects: [infested], deeds: [used-antidote] } } }
            creatures: { infected: { creature: Infecte, thresholds: [1, 3] } }
            nests: { power-plant: { nest: centrale } }
            places: { plant: { region: centrale, notes: [plant-1], nest: centrale } }
            """;
    private static final String TEXTS = """
            infection: { title: Infection, text: [Soigne-toi] }
            infected: { title: Infecté, text: [Il mord, La tête], letter: Lettre une }
            power-plant: { title: La centrale, letter: Lettre trois }
            plant: { title: Centrale, text: [Avec un masque], letter: Lettre deux }
            """;

    private final ServerMock m_server = MockBukkit.mock();
    private final Plugin m_plugin = MockBukkit.createMockPlugin();
    private final Database m_database = TestDatabase.create();
    private final Messages m_messages = TestMessages.create();
    private final Notes m_notes;
    private final Notebooks m_notebooks;
    private final NotebookOpener m_opener;
    private final ReaderPlayer m_player;
    @Nullable
    private NestStatus m_nest = new NestStatus(NestStatus.Access.FREE, Duration.ZERO, 8, Duration.ZERO);

    /**
     * Start the server.
     *
     * @param _folder an empty folder, for the files
     * @throws SQLException if the database cannot be created
     * @throws IOException  if the files cannot be written
     */
    public NotebookServer(Path _folder) throws SQLException, IOException
    {
        Logger logger = Logger.getLogger("test");
        logger.setLevel(Level.OFF);
        MigrationRunner migrations = new MigrationRunner(m_database, logger);
        WorldSchema.migrate(migrations);
        NotebookSchema.migrate(migrations);
        this.m_notes = new Notes(new NoteRepository(m_database), new Background(Runnable::run, Runnable::run, logger));

        for (String language : new String[] {"fr", "en"})
        {
            Files.createDirectories(_folder.resolve("server"));
            Files.writeString(_folder.resolve("server/notebook_" + language + ".yml"), TEXTS);
        }
        Pages pages = ShippedFiles.read(_folder, "notebook.yml", PAGES, NotebookFile::load);
        PageTexts texts = PageTexts.load(_folder.resolve("server"), getClass().getClassLoader(), pages);
        Sessions sessions = new Sessions(new RecordingEventPublisher(), logger);
        this.m_notebooks = new Notebooks(sessions.add(new ProgressRepository(m_database)), pages,
                new NotebookAnnouncer(m_messages, texts));
        this.m_opener = new NotebookOpener(m_notebooks, new NotebookBook(m_messages, pages, texts, m_notes,
                (player, nest) -> Optional.ofNullable(m_nest), player -> false), m_notes, m_messages);

        SessionListener listener = new SessionListener(sessions, m_messages, logger);
        this.m_player = new ReaderPlayer(m_server);
        InetAddress address = InetAddress.getLoopbackAddress();
        listener.onPreLogin(new AsyncPlayerPreLoginEvent(m_player.getName(), address, address, m_player.getUniqueId(), false,
                m_server.createProfile(m_player.getUniqueId(), m_player.getName()), "localhost", null));
        register(listener);
        m_server.addPlayer(m_player);
    }

    /**
     * Get the player, who reads the paths of the texts instead of the texts.
     *
     * @return the player
     */
    public ReaderPlayer player()
    {
        return m_player;
    }

    /**
     * Change where the player stands with every nest. At first they can enter, and win eight tokens.
     *
     * @param _nest the new status, or {@code null} for a nest with a mistake in its file
     */
    public void setNest(@Nullable NestStatus _nest)
    {
        m_nest = _nest;
    }

    /**
     * Get the server.
     *
     * @return the server
     */
    public ServerMock get()
    {
        return m_server;
    }

    /**
     * Get the plugin that owns the tasks.
     *
     * @return the plugin
     */
    public Plugin plugin()
    {
        return m_plugin;
    }

    /**
     * Get the service.
     *
     * @return the notebooks
     */
    public Notebooks notebooks()
    {
        return m_notebooks;
    }

    /**
     * Get what opens the notebook.
     *
     * @return the opener
     */
    public NotebookOpener opener()
    {
        return m_opener;
    }

    /**
     * Listen to the server.
     *
     * @param _listener the listener
     */
    public void register(Listener _listener)
    {
        m_server.getPluginManager().registerEvents(_listener, m_plugin);
    }

    /**
     * Put a note on the map.
     *
     * @param _note the note
     */
    public void place(Note _note)
    {
        m_notes.write(new NotePlace("world", 1, 2, 3), _note, () ->
        {
        }, () ->
        {
            throw new IllegalStateException("Not saved");
        });
    }

    @Override
    public void close()
    {
        m_database.close();
        MockBukkit.unmock();
    }
}
