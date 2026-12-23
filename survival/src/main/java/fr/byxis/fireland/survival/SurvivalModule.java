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
import fr.byxis.fireland.survival.injury.BrokenLegRepository;
import fr.byxis.fireland.survival.injury.FallListener;
import fr.byxis.fireland.survival.injury.Injuries;
import fr.byxis.fireland.survival.injury.InjuryRules;
import fr.byxis.fireland.survival.injury.InjurySettings;
import fr.byxis.fireland.survival.injury.InjuryTask;
import fr.byxis.fireland.survival.injury.MorphineListener;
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
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/**
 * What acts on the body of a player. This is the only class that the plugin has to know: it creates the others. For now
 * it holds the thirst and the broken legs. The other parts of the RFC follow, one at a time.
 */
public class SurvivalModule
{
    private static final String THIRST_FILE = "thirst.yml";
    private static final String INJURY_FILE = "injuries.yml";

    private final Plugin m_plugin;
    private final Messages m_messages;
    private final InstantSource m_clock = InstantSource.system();
    private final SessionStore<Thirst> m_thirst;
    private final ThirstRules m_thirstRules;
    private final InjuryRules m_injuryRules;
    private final Injuries m_injuries;
    private final ItemCatalog m_items;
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
     */
    public SurvivalModule(Plugin _plugin, Database _database, Messages _messages, PlayerDirectory _players,
                          Sessions _sessions, ItemCatalog _items)
    {
        this.m_plugin = _plugin;
        this.m_messages = _messages;
        this.m_thirst = _sessions.add(new ThirstRepository(_database));
        this.m_thirstRules = new ThirstRules(ThirstSettings.from(load(THIRST_FILE)),
                RandomGenerator.getDefault()::nextDouble);
        this.m_injuryRules = new InjuryRules(InjurySettings.from(load(INJURY_FILE)),
                RandomGenerator.getDefault()::nextDouble);
        this.m_injuries = new Injuries(_sessions.add(new BrokenLegRepository(_database)),
                _plugin.getServer().getPluginManager()::callEvent, _messages);
        this.m_items = _items;
        this.m_support = new CommandSupport(_messages, _players);
    }

    private ConfigurationSection load(String _file)
    {
        return ConfigurationFile.load(m_plugin.getDataPath(), _file, SurvivalModule.class.getClassLoader());
    }

    /**
     * Start the listeners and the tasks.
     *
     * @param _contamination infects a player who drank dirty water
     * @param _isInNest      tells if a player is in a nest, where a fall breaks no leg
     */
    public void start(Contamination _contamination, Predicate<Player> _isInNest)
    {
        register(new BodyEffectListener());
        startThirst(_contamination);
        startInjuries(_isInNest);
    }

    private void startThirst(Contamination _contamination)
    {
        register(new ThirstListener(m_thirst, m_thirstRules, _contamination, m_messages, m_clock));
        repeat(ThirstTask.PERIOD_TICKS, new ThirstTask(m_thirst, m_thirstRules, m_messages, m_clock)::run);
        repeat(1, new SprintBlock(this::isThirsty)::run);
    }

    private void startInjuries(Predicate<Player> _isInNest)
    {
        register(new FallListener(m_injuries, m_injuryRules, _isInNest));
        register(new MorphineListener(m_items, m_injuries, m_messages));
        repeat(InjuryTask.PERIOD_TICKS, new InjuryTask(m_injuries)::run);
    }

    private void register(Listener _listener)
    {
        m_plugin.getServer().getPluginManager().registerEvents(_listener, m_plugin);
    }

    private void repeat(long _ticks, Consumer<Collection<? extends Player>> _task)
    {
        m_plugin.getServer().getScheduler().runTaskTimer(m_plugin,
                () -> _task.accept(m_plugin.getServer().getOnlinePlayers()), _ticks, _ticks);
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
     * Get who has a broken leg, and break or heal one.
     *
     * @return the injuries
     */
    public Injuries injuries()
    {
        return m_injuries;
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
