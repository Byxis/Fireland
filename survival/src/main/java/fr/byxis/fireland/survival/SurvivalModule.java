package fr.byxis.fireland.survival;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.config.ConfigurationFile;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.survival.backpack.BackpackPart;
import fr.byxis.fireland.survival.backpack.BackpackSettings;
import fr.byxis.fireland.survival.effect.BodyEffectListener;
import fr.byxis.fireland.survival.thirst.Contamination;
import fr.byxis.fireland.survival.thirst.SprintBlock;
import fr.byxis.fireland.survival.thirst.Thirst;
import fr.byxis.fireland.survival.thirst.ThirstCommand;
import fr.byxis.fireland.survival.thirst.ThirstListener;
import fr.byxis.fireland.survival.thirst.ThirstRepository;
import fr.byxis.fireland.survival.thirst.ThirstRules;
import fr.byxis.fireland.survival.thirst.ThirstSettings;
import fr.byxis.fireland.survival.thirst.ThirstTask;
import java.time.InstantSource;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.InventoryView;
import org.bukkit.plugin.Plugin;

/**
 * What acts on the body of a player. This is the only class that the plugin has to know: it creates the others. For now
 * it holds the thirst and the backpacks. The other parts of the RFC follow, one at a time.
 */
public class SurvivalModule
{
    private static final String THIRST_FILE = "thirst.yml";
    private static final String BACKPACK_FILE = "backpacks.yml";

    private final Plugin m_plugin;
    private final Messages m_messages;
    private final InstantSource m_clock = InstantSource.system();
    private final SessionStore<Thirst> m_thirst;
    private final ThirstRules m_thirstRules;
    private final CommandSupport m_support;
    private final BackpackPart m_backpacks;

    /**
     * Create the module. Call it before the first player joins.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _database the database, with the tables of {@link SurvivalSchema}
     * @param _messages the texts
     * @param _players  every known player
     * @param _sessions the data of the connected players
     * @param _items    recognizes the items
     * @param _acceptsBackpacks tells if a player looks at a chest where a filled backpack can go
     */
    public SurvivalModule(Plugin _plugin, Database _database, Messages _messages, PlayerDirectory _players,
                          Sessions _sessions, ItemCatalog _items, Predicate<InventoryView> _acceptsBackpacks)
    {
        this.m_plugin = _plugin;
        this.m_messages = _messages;
        this.m_thirst = _sessions.add(new ThirstRepository(_database));
        ThirstSettings settings = ThirstSettings.from(load(THIRST_FILE));
        this.m_thirstRules = new ThirstRules(settings, RandomGenerator.getDefault()::nextDouble);
        this.m_support = new CommandSupport(_messages, _players);
        this.m_backpacks = new BackpackPart(_plugin, _database, m_support, _items,
                BackpackSettings.from(load(BACKPACK_FILE)), _acceptsBackpacks);
    }

    private YamlConfiguration load(String _file)
    {
        return ConfigurationFile.load(m_plugin.getDataPath(), _file, SurvivalModule.class.getClassLoader());
    }

    /**
     * Start the listeners and the tasks.
     *
     * @param _contamination infects a player who drank dirty water
     */
    public void start(Contamination _contamination)
    {
        m_plugin.getServer().getPluginManager().registerEvents(new BodyEffectListener(), m_plugin);
        m_plugin.getServer().getPluginManager().registerEvents(
                new ThirstListener(m_thirst, m_thirstRules, _contamination, m_messages, m_clock), m_plugin);
        ThirstTask task = new ThirstTask(m_thirst, m_thirstRules, m_messages, m_clock);
        m_plugin.getServer().getScheduler().runTaskTimer(m_plugin,
                () -> task.run(m_plugin.getServer().getOnlinePlayers()), ThirstTask.PERIOD_TICKS, ThirstTask.PERIOD_TICKS);
        SprintBlock sprintBlock = new SprintBlock(this::isThirsty);
        m_plugin.getServer().getScheduler().runTaskTimer(m_plugin,
                () -> sprintBlock.run(m_plugin.getServer().getOnlinePlayers()), 1, 1);
        m_backpacks.start();
    }

    /**
     * Close and save the backpacks. Call it when the server stops, before the inventories are saved and before the database
     * closes.
     */
    public void stop()
    {
        m_backpacks.stop();
    }

    /**
     * Tell if a connected player is thirsty: no sprint, and the health no longer comes back.
     *
     * @param _player the player
     * @return false if the player is not connected
     */
    public boolean isThirsty(UUID _player)
    {
        return m_thirst.find(_player).filter(m_thirstRules::isThirsty).isPresent();
    }

    /**
     * Get the commands of the module.
     *
     * @return the commands, to register
     */
    public List<CommandProvider> commands()
    {
        return List.of(new ThirstCommand(m_support, m_thirst), m_backpacks.command());
    }
}
