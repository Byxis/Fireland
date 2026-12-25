package fr.byxis.fireland.survival.backpack;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.task.DatabaseWorker;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.SurvivalPermission;
import java.util.Collection;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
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
    private final Messages m_messages;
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
        this.m_messages = _support.messages();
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
     * Show to the staff the first backpack among some items, or tell them why it is not possible.
     *
     * @param _viewer who looks, who needs the permission of the command
     * @param _items  what a player carries, connected or not
     */
    public void inspect(Player _viewer, Collection<ItemStack> _items)
    {
        if (!SurvivalPermission.BACKPACK_SEE.isGivenTo(_viewer))
        {
            m_messages.error(_viewer, SurvivalMessage.BACKPACK_REFUSED);
            return;
        }
        Optional<ItemStack> backpack = _items.stream().filter(m_backpacks::isBackpack).findFirst();
        if (backpack.isEmpty())
        {
            m_messages.info(_viewer, SurvivalMessage.BACKPACK_NONE);
        }
        else if (!m_backpacks.inspect(_viewer, backpack.get()))
        {
            m_messages.info(_viewer, SurvivalMessage.BACKPACK_NEVER_OPENED);
        }
    }

    /**
     * Close a backpack that a player looks at.
     *
     * @param _player   the player
     * @param _backpack any item. Nothing happens if it is not the open backpack
     */
    public void close(Player _player, ItemStack _backpack)
    {
        if (_player.getOpenInventory().getTopInventory().getHolder(false) instanceof Backpack open
                && BackpackItem.number(_backpack).filter(open.number()::equals).isPresent())
        {
            _player.closeInventory();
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
