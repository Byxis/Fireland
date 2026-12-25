package fr.byxis.fireland.notebook;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.nest.NestStatuses;
import fr.byxis.fireland.notebook.book.NotebookBook;
import fr.byxis.fireland.notebook.book.NotebookOpener;
import fr.byxis.fireland.notebook.listener.CreatureKillListener;
import fr.byxis.fireland.notebook.listener.FactListener;
import fr.byxis.fireland.notebook.listener.RecipeButtonListener;
import fr.byxis.fireland.notebook.listener.RecipePanel;
import fr.byxis.fireland.notebook.listener.RegionListener;
import fr.byxis.fireland.notebook.page.NotebookFile;
import fr.byxis.fireland.notebook.page.PageTexts;
import fr.byxis.fireland.notebook.page.Pages;
import fr.byxis.fireland.notebook.player.ProgressRepository;
import fr.byxis.fireland.world.note.Notes;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;
import java.util.logging.Level;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/**
 * The notebook that each player fills while they play.
 */
public class NotebookModule
{
    private static final String MYTHIC_MOBS = "MythicMobs";
    private static final String REGION_EVENTS = "WGRegionEvents";

    private final Plugin m_plugin;
    private final Notes m_notes;
    private final Pages m_pages;
    private final Notebooks m_notebooks;
    private final NotebookOpener m_opener;
    private final CommandProvider m_command;

    /**
     * Read the files and create the module. Call it before the first player joins.
     *
     * @param _plugin   the plugin that owns the listeners
     * @param _database the database, with the tables of {@link NotebookSchema}
     * @param _messages the texts
     * @param _players  every known player
     * @param _sessions the data of the connected players
     * @param _notes    the notes of the map
     * @param _nests    where the players stand with the nests
     * @throws IllegalStateException if a file has a mistake
     */
    public NotebookModule(Plugin _plugin, Database _database, Messages _messages, PlayerDirectory _players, Sessions _sessions,
            Notes _notes, NestStatuses _nests)
    {
        this.m_plugin = _plugin;
        this.m_notes = _notes;
        Path folder = _plugin.getDataPath();
        ClassLoader resources = _plugin.getClass().getClassLoader();
        this.m_pages = NotebookFile.load(folder, resources);
        PageTexts texts = PageTexts.load(folder, resources, m_pages);
        this.m_notebooks = new Notebooks(_sessions.add(new ProgressRepository(_database)), m_pages,
                new NotebookAnnouncer(_messages, texts));
        this.m_opener = new NotebookOpener(m_notebooks, new NotebookBook(_messages, m_pages, texts, _notes,
                _nests::of, Player::hasResourcePack), _notes, _messages);
        this.m_command = new NotebookCommand(new CommandSupport(_messages, _players), m_opener);
    }

    /**
     * Start to listen to the game. The creatures are kept only with MythicMobs, and the regions with WGRegionEvents. The notes of the
     * map must be read before.
     */
    public void start()
    {
        register(new FactListener(m_notebooks));
        register(new RecipeButtonListener(m_plugin, new RecipePanel(), m_opener::open));
        registerIfEnabled(MYTHIC_MOBS, () -> new CreatureKillListener(m_notebooks));
        registerIfEnabled(REGION_EVENTS, () -> new RegionListener(m_notebooks));
        m_pages.notes().stream().filter(name -> m_notes.named(name).isEmpty()).forEach(name -> m_plugin.getLogger()
                .log(Level.WARNING, "notebook.yml waits for the note {0}, but no note of the map has this name", name));
    }

    /**
     * Get the command of the module.
     *
     * @return the command, to register
     */
    public List<CommandProvider> commands()
    {
        return List.of(m_command);
    }

    private void registerIfEnabled(String _plugin, Supplier<Listener> _listener)
    {
        if (m_plugin.getServer().getPluginManager().isPluginEnabled(_plugin))
        {
            register(_listener.get());
        }
        else
        {
            m_plugin.getLogger().warning(_plugin + " is missing, so a part of the notebook stays empty");
        }
    }

    private void register(Listener _listener)
    {
        m_plugin.getServer().getPluginManager().registerEvents(_listener, m_plugin);
    }
}
