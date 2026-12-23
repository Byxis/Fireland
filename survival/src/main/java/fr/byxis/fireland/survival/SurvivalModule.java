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
import fr.byxis.fireland.survival.effect.BodyEffectListener;
import fr.byxis.fireland.survival.equipment.Equipment;
import fr.byxis.fireland.survival.equipment.EquipmentLinks;
import fr.byxis.fireland.survival.equipment.EquipmentSettings;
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
import java.util.random.RandomGenerator;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

/**
 * What acts on the body of a player. This is the only class that the plugin has to know: it creates the others. For now
 * it holds the thirst, the lamp, the parachute and the compass. The other parts of the RFC follow, one at a time.
 */
public class SurvivalModule
{
    private static final String THIRST_FILE = "thirst.yml";
    private static final String EQUIPMENT_FILE = "equipment.yml";

    private final Plugin m_plugin;
    private final Messages m_messages;
    private final InstantSource m_clock = InstantSource.system();
    private final SessionStore<Thirst> m_thirst;
    private final ThirstRules m_thirstRules;
    private final Equipment m_equipment;
    private final CommandSupport m_support;

    /**
     * Create the module. Call it before the first player joins.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _database the database, with the tables of {@link SurvivalSchema}
     * @param _messages the texts
     * @param _players  every known player
     * @param _sessions the data of the connected players
     * @param _items    recognizes the items
     * @param _links    what the equipment needs from the other modules
     */
    public SurvivalModule(Plugin _plugin, Database _database, Messages _messages, PlayerDirectory _players,
                          Sessions _sessions, ItemCatalog _items, EquipmentLinks _links)
    {
        this.m_plugin = _plugin;
        this.m_messages = _messages;
        this.m_thirst = _sessions.add(new ThirstRepository(_database));
        ThirstSettings settings = ThirstSettings.from(load(THIRST_FILE));
        this.m_thirstRules = new ThirstRules(settings, RandomGenerator.getDefault()::nextDouble);
        this.m_equipment = new Equipment(_plugin, _messages, _items, EquipmentSettings.from(load(EQUIPMENT_FILE)), _links);
        this.m_support = new CommandSupport(_messages, _players);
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
        m_equipment.start();
    }

    /**
     * Put the equipment away. Call it when the server stops, before the inventories are saved.
     */
    public void stop()
    {
        m_equipment.stop();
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
        return List.of(new ThirstCommand(m_support, m_thirst));
    }
}
