package fr.byxis.fireland.survival.backpack;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.task.DatabaseWorker;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.items.ItemCatalog;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.inventory.InventoryView;
import org.bukkit.plugin.Plugin;

/**
 * The backpacks of the players. This is the only class of the package that the module has to know.
 */
public class BackpackPart
{
    private final Plugin m_plugin;
    private final Logger m_logger;
    private final DatabaseWorker m_worker;
    private final Backpacks m_backpacks;
    private final BackpackListener m_listener;
    private final CommandProvider m_command;

    /**
     * Create the part.
     *
     * @param _plugin        the plugin that owns the listeners and the tasks
     * @param _database      the database, with the tables of the module
     * @param _support       what the commands share
     * @param _items         recognizes the backpacks
     * @param _settings      the values of the file
     * @param _acceptsFilled tells if a player looks at a chest where a filled backpack can go
     */
    public BackpackPart(Plugin _plugin, Database _database, CommandSupport _support, ItemCatalog _items,
                        BackpackSettings _settings, Predicate<InventoryView> _acceptsFilled)
    {
        this.m_plugin = _plugin;
        this.m_logger = _plugin.getLogger();
        this.m_worker = new DatabaseWorker("backpacks", m_logger);
        this.m_backpacks = new Backpacks(new BackpackRepository(_database), m_worker.background(), _items, _settings,
                _support.messages(), m_logger);
        this.m_listener = new BackpackListener(m_backpacks, _acceptsFilled, _support.messages());
        this.m_command = new BackpackCommand(_support, m_backpacks);
    }

    /**
     * Start the listener and the task.
     */
    public void start()
    {
        m_plugin.getServer().getPluginManager().registerEvents(m_listener, m_plugin);
        m_plugin.getServer().getScheduler().runTaskTimer(m_plugin, m_worker::runAnswers, 1, 1);
    }

    /**
     * Close and save every backpack. Call it when the server stops, before the inventories are saved and before the database
     * closes.
     */
    public void stop()
    {
        m_backpacks.closeAll();
        m_backpacks.saveAll();
        m_worker.close();
        if (m_backpacks.countUnsaved() > 0)
        {
            m_logger.log(Level.SEVERE, "The last changes of {0} backpacks are lost", m_backpacks.countUnsaved());
        }
    }

    /**
     * Get the command that looks into the backpacks.
     *
     * @return the command, to register
     */
    public CommandProvider command()
    {
        return m_command;
    }
}
