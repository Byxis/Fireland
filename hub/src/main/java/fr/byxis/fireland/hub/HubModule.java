package fr.byxis.fireland.hub;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.config.ConfigurationFile;
import fr.byxis.fireland.core.message.Languages;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.economy.EconomyModule;
import fr.byxis.fireland.hub.chat.MentionListener;
import fr.byxis.fireland.hub.discord.DiscordCommand;
import fr.byxis.fireland.hub.language.LanguageCommand;
import fr.byxis.fireland.hub.player.HubPlayer;
import fr.byxis.fireland.hub.player.HubPlayerRepository;
import fr.byxis.fireland.hub.player.HubPlayers;
import fr.byxis.fireland.hub.restart.PlannedRestart;
import fr.byxis.fireland.hub.restart.RestartCommand;
import fr.byxis.fireland.hub.restart.RestartSettings;
import fr.byxis.fireland.hub.sidebar.SidebarCommand;
import fr.byxis.fireland.hub.sidebar.SidebarReader;
import fr.byxis.fireland.hub.sidebar.Sidebars;
import fr.byxis.fireland.hub.staff.ElytraBoost;
import fr.byxis.fireland.hub.staff.FlySpeedCommand;
import fr.byxis.fireland.hub.staff.RenameCommand;
import fr.byxis.fireland.hub.staff.StackCommand;
import fr.byxis.fireland.hub.staff.VisionCommand;
import fr.byxis.fireland.hub.welcome.AgeCommand;
import fr.byxis.fireland.hub.welcome.PendingAnswers;
import fr.byxis.fireland.hub.welcome.Rules;
import fr.byxis.fireland.hub.welcome.RulesCommand;
import fr.byxis.fireland.hub.welcome.Welcome;
import fr.byxis.fireland.hub.welcome.WelcomeDialogs;
import fr.byxis.fireland.hub.welcome.WelcomeListener;
import fr.byxis.fireland.hub.welcome.WelcomeSettings;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.progression.ProgressionModule;
import fr.byxis.fireland.survival.SurvivalModule;
import java.time.InstantSource;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Predicate;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * What touches every module, or belongs to none of them. This is the only class that the plugin has to know: it creates
 * the others. For now it holds the windows of the first connection, the choice of the language, the mentions of the chat,
 * the sidebar, the planned restart and the commands of the staff. The other parts of the RFC follow, one at a time.
 */
public class HubModule
{
    private static final String FILE = "hub.yml";
    private static final long TICKS_PER_SECOND = 20;

    private final Plugin m_plugin;
    private final CommandSupport m_support;
    private final ItemCatalog m_items;
    private final SessionStore<HubPlayer> m_choices;
    private final HubPlayers m_players;
    private final WelcomeSettings m_welcomeSettings;
    private final WelcomeDialogs m_dialogs;
    private final PendingAnswers m_answers = new PendingAnswers();
    private final PlannedRestart m_restart;
    private final InstantSource m_clock = InstantSource.system();

    /**
     * Create the module. Call it before the first player joins.
     *
     * @param _plugin    the plugin that owns the listeners and the tasks
     * @param _database  the database, with the tables of {@link HubSchema}
     * @param _messages  the texts
     * @param _languages the language of each player, which follows the choices made here
     * @param _players   every known player
     * @param _sessions  the data of the connected players
     * @param _items     the items of the game
     * @throws IllegalStateException if a file of the module has a mistake
     */
    public HubModule(Plugin _plugin, Database _database, Messages _messages, Languages _languages,
                     PlayerDirectory _players, Sessions _sessions, ItemCatalog _items)
    {
        this.m_plugin = _plugin;
        this.m_support = new CommandSupport(_messages, _players);
        this.m_items = _items;
        HubPlayerRepository repository = new HubPlayerRepository(_database);
        this.m_choices = _sessions.add(repository);
        this.m_players = new HubPlayers(repository, m_choices);
        _languages.follow(player -> m_choices.find(player).flatMap(HubPlayer::language));
        ClassLoader resources = HubModule.class.getClassLoader();
        YamlConfiguration file = ConfigurationFile.load(_plugin.getDataPath(), FILE, resources);
        this.m_welcomeSettings = WelcomeSettings.from(file);
        this.m_dialogs = new WelcomeDialogs(_messages, Rules.load(_plugin.getDataPath(), resources),
                m_welcomeSettings.minimumAge());
        this.m_restart = new PlannedRestart(_plugin.getServer(), _plugin.getServer()::restart, _messages,
                RestartSettings.from(file), m_clock);
    }

    /**
     * Start the listeners and the tasks.
     *
     * @param _economy     the money, for the sidebar
     * @param _progression the ranks and the levels, for the sidebar
     * @param _survival    the thirst, the infection and the stealth, for the sidebar
     * @param _isWanted    tells if a player has a bounty, as long as no module knows it
     */
    public void start(EconomyModule _economy, ProgressionModule _progression, SurvivalModule _survival,
                      Predicate<Player> _isWanted)
    {
        startSidebars(new SidebarReader(_economy, _progression, _survival, _isWanted));
        Server server = m_plugin.getServer();
        Welcome welcome = new Welcome(m_players, m_welcomeSettings.rulesVersion(), m_clock);
        server.getPluginManager().registerEvents(new WelcomeListener(welcome, m_players, m_dialogs, m_answers,
                m_welcomeSettings.timeToAnswer(), m_clock, m_plugin.getLogger()), m_plugin);
        server.getPluginManager().registerEvents(new MentionListener(server), m_plugin);
        server.getScheduler().runTaskTimer(m_plugin, m_restart::run, TICKS_PER_SECOND, TICKS_PER_SECOND);
        ElytraBoost boost = new ElytraBoost();
        server.getScheduler().runTaskTimer(m_plugin, () -> boost.run(server.getOnlinePlayers()), 1, 1);
    }

    private void startSidebars(SidebarReader _reader)
    {
        Server server = m_plugin.getServer();
        Sidebars sidebars = new Sidebars(server.getScoreboardManager(), _reader::read, m_support.messages(), m_choices);
        server.getPluginManager().registerEvents(sidebars, m_plugin);
        server.getScheduler().runTaskTimer(m_plugin, () -> sidebars.run(server.getOnlinePlayers()),
                Sidebars.PERIOD_TICKS, Sidebars.PERIOD_TICKS);
    }

    /**
     * Stop waiting for the players who did not answer the first questions. Call it when the plugin stops.
     */
    public void stop()
    {
        m_answers.cancelAll();
    }

    /**
     * Get the commands of the module.
     *
     * @return the commands, to register
     */
    public List<CommandProvider> commands()
    {
        Executor background = task -> m_plugin.getServer().getScheduler().runTaskAsynchronously(m_plugin, task);
        return List.of(new RestartCommand(m_restart, m_support.messages()), new VisionCommand(m_support),
                new FlySpeedCommand(m_support), new RenameCommand(m_support, m_items), new StackCommand(m_support),
                new LanguageCommand(m_support, m_choices), new RulesCommand(m_support, m_dialogs),
                new AgeCommand(m_support, m_players, background, m_plugin.getLogger()),
                new DiscordCommand(m_support.messages()), new SidebarCommand(m_support, m_choices));
    }
}
