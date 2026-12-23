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
import fr.byxis.fireland.survival.stealth.Monsters;
import fr.byxis.fireland.survival.stealth.SeasonCalendar;
import fr.byxis.fireland.survival.stealth.SeasonCommand;
import fr.byxis.fireland.survival.stealth.ShotListener;
import fr.byxis.fireland.survival.stealth.ShotNoise;
import fr.byxis.fireland.survival.stealth.Stealth;
import fr.byxis.fireland.survival.stealth.StealthListener;
import fr.byxis.fireland.survival.stealth.StealthReader;
import fr.byxis.fireland.survival.stealth.StealthRules;
import fr.byxis.fireland.survival.stealth.StealthSettings;
import fr.byxis.fireland.survival.stealth.Traces;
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
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

/**
 * What acts on the body of a player. This is the only class that the plugin has to know: it creates the others. For now
 * it holds the thirst and the stealth. The other parts of the RFC follow, one at a time.
 */
public class SurvivalModule
{
    private static final String THIRST_FILE = "thirst.yml";
    private static final String STEALTH_FILE = "stealth.yml";
    private static final String WEAPONMECHANICS = "WeaponMechanics";

    private final Plugin m_plugin;
    private final Messages m_messages;
    private final InstantSource m_clock = InstantSource.system();
    private final SessionStore<Thirst> m_thirst;
    private final ThirstRules m_thirstRules;
    private final ItemCatalog m_items;
    private final StealthSettings m_stealthSettings;
    private final StealthRules m_stealthRules;
    private final Traces m_traces;
    private final SeasonCalendar m_seasons;
    private final StealthReader m_stealth;
    private final CommandSupport m_support;

    /**
     * Create the module. Call it when the main world is loaded, before the first player joins.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _database the database, with the tables of {@link SurvivalSchema}
     * @param _messages the texts
     * @param _players  every known player
     * @param _sessions the data of the connected players
     * @param _items    recognizes the items
     */
    public SurvivalModule(Plugin _plugin, Database _database, Messages _messages, PlayerDirectory _players,
                          Sessions _sessions, ItemCatalog _items)
    {
        this.m_plugin = _plugin;
        this.m_messages = _messages;
        this.m_thirst = _sessions.add(new ThirstRepository(_database));
        ThirstSettings settings = ThirstSettings.from(load(THIRST_FILE));
        this.m_thirstRules = new ThirstRules(settings, RandomGenerator.getDefault()::nextDouble);
        this.m_items = _items;
        this.m_stealthSettings = StealthSettings.from(load(STEALTH_FILE));
        this.m_stealthRules = new StealthRules(m_stealthSettings);
        this.m_traces = new Traces(m_stealthSettings.traceDurations(), m_clock);
        this.m_seasons = new SeasonCalendar(_plugin.getServer().getWorlds().getFirst());
        this.m_stealth = new StealthReader(m_stealthRules, m_stealthSettings.camouflage(), m_traces, _items,
                m_seasons::current);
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
        startStealth();
    }

    private void startStealth()
    {
        PluginManager plugins = m_plugin.getServer().getPluginManager();
        Monsters monsters = new Monsters(m_stealthSettings.otherMonsters());
        plugins.registerEvents(new StealthListener(m_traces, m_stealth, m_stealthRules, monsters), m_plugin);
        if (plugins.isPluginEnabled(WEAPONMECHANICS))
        {
            ShotNoise noise = new ShotNoise(m_traces, monsters, RandomGenerator.getDefault()::nextDouble);
            plugins.registerEvents(new ShotListener(noise, m_stealthRules, m_items), m_plugin);
        }
        else
        {
            m_plugin.getLogger().warning("WeaponMechanics is missing, so the shots do not bring the monsters");
        }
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
     * Tell how well a player is hidden from the monsters now.
     *
     * @param _player a connected player
     * @return their stealth
     */
    public Stealth stealthOf(Player _player)
    {
        return m_stealth.read(_player);
    }

    /**
     * Get the commands of the module.
     *
     * @return the commands, to register
     */
    public List<CommandProvider> commands()
    {
        return List.of(new ThirstCommand(m_support, m_thirst), new SeasonCommand(m_messages, m_seasons));
    }
}
