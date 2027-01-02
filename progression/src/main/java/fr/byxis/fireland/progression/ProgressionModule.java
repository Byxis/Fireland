package fr.byxis.fireland.progression;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.common.time.PlayerTime;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.economy.EconomyModule;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.progression.command.LevelCommand;
import fr.byxis.fireland.progression.command.NationCommand;
import fr.byxis.fireland.progression.command.QuestsCommand;
import fr.byxis.fireland.progression.command.RankCommand;
import fr.byxis.fireland.progression.grade.GradeListener;
import fr.byxis.fireland.progression.grade.GradeMessages;
import fr.byxis.fireland.progression.level.ExperienceFile;
import fr.byxis.fireland.progression.level.LevelFile;
import fr.byxis.fireland.progression.level.LevelRewards;
import fr.byxis.fireland.progression.level.Levels;
import fr.byxis.fireland.progression.listener.CreatureKillListener;
import fr.byxis.fireland.progression.listener.CreatureKills;
import fr.byxis.fireland.progression.listener.PlayerKillListener;
import fr.byxis.fireland.progression.listener.ProgressionAnnouncer;
import fr.byxis.fireland.progression.listener.QuestListener;
import fr.byxis.fireland.progression.listener.RegionListener;
import fr.byxis.fireland.progression.menu.LevelMenu;
import fr.byxis.fireland.progression.menu.QuestMenu;
import fr.byxis.fireland.progression.nation.NationDialog;
import fr.byxis.fireland.progression.nation.NationRules;
import fr.byxis.fireland.progression.nation.NationShop;
import fr.byxis.fireland.progression.nation.Nations;
import fr.byxis.fireland.progression.player.PlayerProgress;
import fr.byxis.fireland.progression.player.PlayerProgressRepository;
import fr.byxis.fireland.progression.quest.QuestFile;
import fr.byxis.fireland.progression.quest.QuestTexts;
import fr.byxis.fireland.progression.quest.Quests;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.permissions.Permissible;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

/**
 * The levels, the nations, the quests of the day and the messages of the paid ranks.
 */
public class ProgressionModule
{
    private static final long TICKS_PER_SECOND = 20;
    private static final String MYTHIC_MOBS = "MythicMobs";
    private static final String REGION_EVENTS = "WGRegionEvents";

    private final Plugin m_plugin;
    private final Messages m_messages;
    private final SessionStore<PlayerProgress> m_players;
    private final Clock m_clock = Clock.system(PlayerTime.ZONE);
    private final ExperienceFile m_experience;
    private final QuestTexts m_questTexts;
    private final GradeMessages m_grades;
    private final Predicate<Player> m_infected;
    private final Levels m_levels;
    private final Nations m_nations;
    private final Quests m_quests;
    private final NationDialog m_nationDialog;
    private final LevelMenu m_levelMenu;
    private final QuestMenu m_questMenu;
    private final List<CommandProvider> m_commands;
    private final PlayerProgressRepository m_repository;
    private final Background m_background;

    /**
     * Read the files and create the module. Call it before the first player joins.
     *
     * @param _plugin      the plugin that owns the listeners and the tasks
     * @param _database    the database, with the tables of {@link ProgressionSchema}
     * @param _messages    the texts
     * @param _players     every known player
     * @param _sessions    the data of the connected players
     * @param _economy     the money, the tokens and the boosters
     * @param _items       the items of the rewards
     * @param _permissions gives a permission to a player for ever
     * @param _infected    tells, during a death, if the infection is the cause
     * @throws IllegalStateException if a file has a mistake
     */
    public ProgressionModule(Plugin _plugin, Database _database, Messages _messages, PlayerDirectory _players,
            Sessions _sessions, EconomyModule _economy, ItemCatalog _items, BiConsumer<Player, String> _permissions,
            Predicate<Player> _infected)
    {
        this.m_plugin = _plugin;
        this.m_messages = _messages;
        this.m_infected = _infected;
        Path folder = _plugin.getDataPath();
        ClassLoader resources = _plugin.getClass().getClassLoader();
        EventPublisher events = _plugin.getServer().getPluginManager()::callEvent;
        this.m_experience = ExperienceFile.load(folder, resources);
        LevelFile levelFile = LevelFile.load(folder, resources, m_experience.curve().maximum(), _items::contains);
        NationRules rules = NationRules.load(folder, resources);
        QuestFile questFile = QuestFile.load(folder, resources);
        this.m_questTexts = QuestTexts.load(folder, resources, questFile.book());
        this.m_grades = GradeMessages.load(folder, resources);

        this.m_repository = new PlayerProgressRepository(_database);
        this.m_background = new Background(
                task -> _plugin.getServer().getScheduler().runTaskAsynchronously(_plugin, task),
                task -> _plugin.getServer().getScheduler().runTask(_plugin, task), _plugin.getLogger());
        this.m_players = _sessions.add(m_repository);
        this.m_levels = new Levels(m_players, m_experience, levelFile, _economy.boosters()::experiencePercent, events);
        this.m_nations = new Nations(m_players, rules, events);
        this.m_quests = new Quests(m_players, questFile, _economy.wallet(), _economy.tokens(), m_levels, events,
                m_clock, RandomGenerator.getDefault());

        NationShop shop = new NationShop(m_nations, _economy.wallet(), _economy.tokens(), _economy.cashier(),
                _messages);
        this.m_nationDialog = new NationDialog(m_nations, shop, _messages);
        LevelRewards rewards = new LevelRewards(m_players, levelFile, id -> _items.create(id, 1), _economy.wallet(),
                _economy.tokens(), _permissions);
        this.m_levelMenu = new LevelMenu(m_levels, rewards, m_nations, m_nationDialog, _messages);
        this.m_questMenu = new QuestMenu(m_quests, questFile, m_questTexts, _messages);

        CommandSupport support = new CommandSupport(_messages, _players);
        this.m_commands = List.of(new LevelCommand(support, m_levels, m_levelMenu),
                new NationCommand(support, m_nationDialog, m_nations), new QuestsCommand(support, m_quests, m_questMenu),
                new RankCommand(support, m_grades));
    }

    /**
     * Start to listen to the game. The creatures count only with MythicMobs, and the regions with WGRegionEvents.
     */
    public void start()
    {
        register(new PlayerKillListener(m_players, m_levels, m_nations, m_clock), new QuestListener(m_quests),
                new ProgressionAnnouncer(m_messages, m_questTexts),
                new GradeListener(m_grades, m_messages, m_infected));
        registerIfEnabled(MYTHIC_MOBS, () -> new CreatureKillListener(
                new CreatureKills(m_experience, m_levels, m_nations, m_quests, m_plugin.getLogger())));
        registerIfEnabled(REGION_EVENTS, () -> new RegionListener(m_quests));
        m_plugin.getServer().getScheduler().runTaskTimer(m_plugin,
                () -> m_plugin.getServer().getOnlinePlayers().forEach(m_quests::refresh),
                TICKS_PER_SECOND, TICKS_PER_SECOND);
    }

    /**
     * Get the levels.
     *
     * @return the levels
     */
    public Levels levels()
    {
        return m_levels;
    }

    /**
     * Get the nations and the ranks.
     *
     * @return the nations
     */
    public Nations nations()
    {
        return m_nations;
    }

    /**
     * Get the quests of the day.
     *
     * @return the quests
     */
    public Quests quests()
    {
        return m_quests;
    }

    /**
     * Get the choice of a nation, for the intendant.
     *
     * @return the windows
     */
    public NationDialog nationDialog()
    {
        return m_nationDialog;
    }

    /**
     * Get the menu of the levels, for the intendant.
     *
     * @return the menu
     */
    public LevelMenu levelMenu()
    {
        return m_levelMenu;
    }

    /**
     * Get the menu of the quests, for the intendant.
     *
     * @return the menu
     */
    public QuestMenu questMenu()
    {
        return m_questMenu;
    }

    /**
     * Get the progress of any player, connected or not. The database is read off the main thread.
     *
     * @param _player    the player
     * @param _answer    receives the progress on the main thread, at once if it is already in memory
     * @param _onFailure runs on the main thread if the database cannot be read
     */
    public void readProgress(UUID _player, Consumer<PlayerProgress> _answer, Runnable _onFailure)
    {
        m_players.find(_player).ifPresentOrElse(_answer,
                () -> m_background.run(() -> m_repository.load(_player), _answer, _onFailure));
    }

    /**
     * Get the paid rank of a connected player.
     *
     * @param _player the player
     * @return the identifier of the rank, or empty without any
     */
    public Optional<String> gradeOf(Permissible _player)
    {
        return m_grades.gradeOf(_player);
    }

    /**
     * Get the commands of the module.
     *
     * @return the commands, to register
     */
    public List<CommandProvider> commands()
    {
        return m_commands;
    }

    private void registerIfEnabled(String _plugin, Supplier<Listener> _listener)
    {
        if (m_plugin.getServer().getPluginManager().isPluginEnabled(_plugin))
        {
            register(_listener.get());
        }
        else
        {
            m_plugin.getLogger().warning(_plugin + " is missing, so a part of the quests and of the levels is stopped");
        }
    }

    private void register(Listener... _listeners)
    {
        PluginManager plugins = m_plugin.getServer().getPluginManager();
        for (Listener listener : _listeners)
        {
            plugins.registerEvents(listener, m_plugin);
        }
    }
}
