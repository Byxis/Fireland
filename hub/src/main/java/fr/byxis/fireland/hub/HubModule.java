package fr.byxis.fireland.hub;

import com.sk89q.worldedit.WorldEdit;
import fr.byxis.fireland.analytics.fact.FactType;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.config.ConfigurationFile;
import fr.byxis.fireland.core.message.Languages;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.economy.EconomyModule;
import fr.byxis.fireland.faction.FactionModule;
import fr.byxis.fireland.faction.bounty.BountyModule;
import fr.byxis.fireland.faction.bunker.BunkerModule;
import fr.byxis.fireland.hub.building.AllowedCommands;
import fr.byxis.fireland.hub.building.AxiomLock;
import fr.byxis.fireland.hub.building.BuildCommand;
import fr.byxis.fireland.hub.building.BuildListener;
import fr.byxis.fireland.hub.building.BuildMode;
import fr.byxis.fireland.hub.building.BuildNotes;
import fr.byxis.fireland.hub.building.BuildRefusal;
import fr.byxis.fireland.hub.building.BuildSettings;
import fr.byxis.fireland.hub.building.InventoryAside;
import fr.byxis.fireland.hub.building.MapLock;
import fr.byxis.fireland.hub.building.MapLockListener;
import fr.byxis.fireland.hub.building.WorldEditLock;
import fr.byxis.fireland.hub.chat.MentionListener;
import fr.byxis.fireland.hub.discord.DiscordCommand;
import fr.byxis.fireland.hub.language.LanguageCommand;
import fr.byxis.fireland.hub.map.MapCommand;
import fr.byxis.fireland.hub.map.MapUpdater;
import fr.byxis.fireland.hub.map.MapUpdates;
import fr.byxis.fireland.hub.map.MapZones;
import fr.byxis.fireland.hub.map.RealMap;
import fr.byxis.fireland.hub.map.UpdateFiles;
import fr.byxis.fireland.hub.map.UpdateListener;
import fr.byxis.fireland.hub.map.WallListener;
import fr.byxis.fireland.hub.map.ZoneBar;
import fr.byxis.fireland.hub.map.ZoneCommand;
import fr.byxis.fireland.hub.map.ZoneEditor;
import fr.byxis.fireland.hub.map.ZoneFiles;
import fr.byxis.fireland.hub.map.ZoneListener;
import fr.byxis.fireland.hub.map.ZoneReview;
import fr.byxis.fireland.hub.map.ZoneWorker;
import fr.byxis.fireland.hub.menu.Auctions;
import fr.byxis.fireland.hub.menu.HubCommand;
import fr.byxis.fireland.hub.menu.MainMenu;
import fr.byxis.fireland.hub.menu.MainMenuEntries;
import fr.byxis.fireland.hub.moderation.HiddenStaff;
import fr.byxis.fireland.hub.moderation.Interruption;
import fr.byxis.fireland.hub.moderation.ModCommand;
import fr.byxis.fireland.hub.moderation.ReturnPlaces;
import fr.byxis.fireland.hub.moderation.ReturnPoints;
import fr.byxis.fireland.hub.moderation.StaffMode;
import fr.byxis.fireland.hub.moderation.StaffModeListener;
import fr.byxis.fireland.hub.moderation.StaffWeaponListener;
import fr.byxis.fireland.hub.moderation.WorldTerrain;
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
import fr.byxis.fireland.hub.statistics.EconomyFactListener;
import fr.byxis.fireland.hub.statistics.EconomyFactType;
import fr.byxis.fireland.hub.statistics.InfectionFactListener;
import fr.byxis.fireland.hub.statistics.InfectionFactType;
import fr.byxis.fireland.hub.statistics.InjuryFactListener;
import fr.byxis.fireland.hub.statistics.InjuryFactType;
import fr.byxis.fireland.hub.statistics.NestFactListener;
import fr.byxis.fireland.hub.statistics.NestFactType;
import fr.byxis.fireland.hub.statistics.ProgressionFactListener;
import fr.byxis.fireland.hub.statistics.ProgressionFactType;
import fr.byxis.fireland.hub.welcome.AgeCommand;
import fr.byxis.fireland.hub.welcome.PendingAnswers;
import fr.byxis.fireland.hub.welcome.Rules;
import fr.byxis.fireland.hub.welcome.RulesCommand;
import fr.byxis.fireland.hub.welcome.Welcome;
import fr.byxis.fireland.hub.welcome.WelcomeDialogs;
import fr.byxis.fireland.hub.welcome.WelcomeListener;
import fr.byxis.fireland.hub.welcome.WelcomeSettings;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.nest.NestModule;
import fr.byxis.fireland.progression.ProgressionModule;
import fr.byxis.fireland.survival.SurvivalModule;
import fr.byxis.fireland.world.WorldModule;
import java.nio.file.Path;
import java.time.InstantSource;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.function.BiPredicate;
import java.util.stream.Stream;
import org.bukkit.Server;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

/**
 * What touches every module, or belongs to none of them. This is the only class that the plugin has to know: it creates
 * the others. For now it holds the windows of the first connection, the choice of the language, the mentions of the chat,
 * the main menu, the sidebar, the planned restart, the commands of the staff and the facts sent to the statistics. The names
 * above the heads follow.
 */
public class HubModule
{
    private static final String FILE = "hub.yml";
    private static final String WEAPONMECHANICS = "WeaponMechanics";
    private static final String AXIOM = "AxiomPaper";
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
    private StaffMode m_staffMode;
    private BuildMode m_buildMode;
    private MapLock m_mapLock;
    private MapZones m_zones;
    private ZoneReview m_zoneReview;
    private ZoneEditor m_zoneEditor;
    private MapUpdates m_updates;
    private MainMenu m_menu;
    private BiPredicate<Player, Runnable> m_nationChoice;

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
     * @param _facts       where the statistics are recorded
     * @param _economy     the money and the boosters
     * @param _progression the ranks, the levels and the quests
     * @param _survival    the thirst, the infection and the stealth
     * @param _factions    the menu of the faction
     * @param _bounties    the players with a bounty, and their menu
     * @param _nests       the calendar of the nests
     */
    public void start(PlayerFacts _facts, EconomyModule _economy, ProgressionModule _progression, SurvivalModule _survival,
                      FactionModule _factions, BountyModule _bounties, NestModule _nests)
    {
        m_plugin.getServer().getPluginManager().registerEvents(new EconomyFactListener(_facts), m_plugin);
        m_plugin.getServer().getPluginManager().registerEvents(new ProgressionFactListener(_facts), m_plugin);
        m_plugin.getServer().getPluginManager().registerEvents(new InfectionFactListener(_facts), m_plugin);
        m_plugin.getServer().getPluginManager().registerEvents(new InjuryFactListener(_facts), m_plugin);
        m_plugin.getServer().getPluginManager().registerEvents(new NestFactListener(_facts), m_plugin);
        createMenu(_economy, _progression, _factions, _bounties, _nests);
        startSidebars(new SidebarReader(_economy, _progression, _survival, _bounties.bounties()));
        Server server = m_plugin.getServer();
        Welcome welcome = new Welcome(m_players, m_welcomeSettings.rulesVersion(), m_clock);
        server.getPluginManager().registerEvents(new WelcomeListener(welcome, m_players, m_dialogs, m_answers,
                m_welcomeSettings.timeToAnswer(), m_clock, m_plugin.getLogger()), m_plugin);
        server.getPluginManager().registerEvents(new MentionListener(server), m_plugin);
        server.getScheduler().runTaskTimer(m_plugin, m_restart::run, TICKS_PER_SECOND, TICKS_PER_SECOND);
        ElytraBoost boost = new ElytraBoost();
        server.getScheduler().runTaskTimer(m_plugin, () -> boost.run(server.getOnlinePlayers()), 1, 1);
    }

    /**
     * Start the build mode, and close the real map to the builders. Call it before the staff mode and before the first player
     * joins.
     *
     * @param _survival tells who is in combat
     * @param _travels  tells who waits for a trip
     * @param _nests    tells who is in a nest
     * @param _bunkers  tells who is in a bunker
     * @param _world    gives the respawn points
     * @throws IllegalStateException if {@code build.yml} has a mistake
     */
    public void startBuildMode(SurvivalModule _survival, Travels _travels, NestModule _nests, BunkerModule _bunkers,
                               WorldModule _world)
    {
        BuildSettings settings = BuildSettings.load(m_plugin.getDataPath(), HubModule.class.getClassLoader());
        List<BuildRefusal> refusals = List.of(
                new BuildRefusal(player -> m_staffMode.isInside(player.getUniqueId()), HubMessage.BUILD_STAFF_MODE),
                new BuildRefusal(player -> _survival.isInCombat(player.getUniqueId()), HubMessage.BUILD_COMBAT),
                new BuildRefusal(player -> _nests.isInNest(player) || _bunkers.exitOf(player).isPresent(),
                        HubMessage.BUILD_CLOSED_PLACE),
                new BuildRefusal(_travels::isTraveling, HubMessage.BUILD_TRIP));
        ReturnPlaces places = new ReturnPlaces(new WorldTerrain(), _world::respawnPointOf);
        m_buildMode = new BuildMode(settings.world(), refusals, places, new ReturnPoints(m_plugin, "build-mode"),
                new ReturnPoints(m_plugin, "build-place"), new InventoryAside(m_plugin), m_support.messages(),
                m_plugin.getLogger());
        m_mapLock = new MapLock(m_plugin, settings.closedWorlds(), m_support.messages());
        Server server = m_plugin.getServer();
        PluginManager plugins = server.getPluginManager();
        plugins.registerEvents(new BuildListener(m_buildMode, new AllowedCommands(settings, this::findOwner),
                m_support.messages()), m_plugin);
        plugins.registerEvents(new MapLockListener(m_mapLock), m_plugin);
        if (plugins.isPluginEnabled(AXIOM))
        {
            plugins.registerEvents(new AxiomLock(m_mapLock), m_plugin);
        }
        WorldEdit.getInstance().getEventBus().register(new WorldEditLock(m_mapLock, settings.operationLimit(),
                () -> server.getOnlinePlayers().stream().anyMatch(player -> !m_buildMode.isInside(player))));
        server.getScheduler().runTaskTimer(m_plugin, m_buildMode::run, BuildMode.PERIOD_TICKS, BuildMode.PERIOD_TICKS);
        startZones(settings, places);
    }

    private void startZones(BuildSettings _settings, ReturnPlaces _places)
    {
        Path folder = m_plugin.getDataPath().resolve("map");
        ZoneFiles files = new ZoneFiles(folder);
        ZoneWorker worker = new ZoneWorker(m_plugin, _settings.world(), _settings.map(), files);
        m_zones = new MapZones(files);
        m_zoneReview = new ZoneReview(m_buildMode, m_zones, files, worker::compare, worker::freeze, worker::refresh,
                m_support.messages(), m_plugin.getLogger());
        m_zoneEditor = new ZoneEditor(m_buildMode, m_zones, m_zoneReview::isBusy, ZoneEditor::readSelection,
                _settings.zoneLimit(), m_support.messages());
        UpdateFiles updateFiles = new UpdateFiles(folder, files);
        RealMap map = new RealMap(m_plugin, _settings.map());
        MapUpdater updater = new MapUpdater(updateFiles, m_zones, map, m_plugin.getLogger());
        m_updates = new MapUpdates(updateFiles, m_zones, m_zoneReview::isBusy, map, updater::state, m_support.messages());
        Server server = m_plugin.getServer();
        server.getPluginManager().registerEvents(new UpdateListener(updater, m_support.messages()), m_plugin);
        server.getPluginManager().registerEvents(new WallListener(m_plugin, _settings.map(), map, _places), m_plugin);
        server.getScheduler().runTask(m_plugin, updater::run);
        server.getPluginManager().registerEvents(new ZoneListener(m_zoneReview), m_plugin);
        server.getScheduler().runTaskTimer(m_plugin, new ZoneBar(m_buildMode, m_zones, m_support.messages())::run,
                ZoneBar.PERIOD_TICKS, ZoneBar.PERIOD_TICKS);
    }

    private Optional<String> findOwner(String _command)
    {
        return m_plugin.getServer().getCommandMap().getCommand(_command) instanceof PluginIdentifiableCommand command
                ? Optional.of(command.getPlugin().getName()) : Optional.empty();
    }

    /**
     * Start the staff mode. Call it before the first player joins, because the mode of a moderator who left ends at their next
     * connection.
     *
     * @param _survival ends a combat
     * @param _travels  cancels a trip
     * @param _nests    ends a visit in a nest
     * @param _bunkers  gives where the exit of a bunker leads
     * @param _world    gives the respawn points
     */
    public void startStaffMode(SurvivalModule _survival, Travels _travels, NestModule _nests, BunkerModule _bunkers,
                               WorldModule _world)
    {
        Interruption interruption = new Interruption(List.of(m_buildMode::interrupt, _survival::interrupt, _travels::cancel),
                List.of(_nests::leaveGroup, _bunkers::exitOf));
        m_staffMode = new StaffMode(interruption, new ReturnPlaces(new WorldTerrain(), _world::respawnPointOf),
                new ReturnPoints(m_plugin, "staff-mode"), new HiddenStaff(m_plugin), m_support.messages(), m_plugin.getLogger());
        PluginManager plugins = m_plugin.getServer().getPluginManager();
        plugins.registerEvents(new StaffModeListener(m_staffMode, m_support.messages()), m_plugin);
        if (plugins.isPluginEnabled(WEAPONMECHANICS))
        {
            plugins.registerEvents(new StaffWeaponListener(m_staffMode), m_plugin);
        }
        m_plugin.getServer().getScheduler().runTaskTimer(m_plugin, m_staffMode::run, StaffMode.PERIOD_TICKS,
                StaffMode.PERIOD_TICKS);
    }

    private void createMenu(EconomyModule _economy, ProgressionModule _progression, FactionModule _factions,
                            BountyModule _bounties, NestModule _nests)
    {
        Optional<Auctions> auctions = Optional.of(new Auctions(m_plugin))
                .filter(access -> m_plugin.getServer().getPluginManager().getPlugin(Auctions.PLUGIN) != null);
        if (auctions.isEmpty())
        {
            m_plugin.getLogger().warning(Auctions.PLUGIN + " is missing, so the main menu does not show the auctions");
        }
        m_menu = new MainMenu(m_support.messages(),
                new MainMenuEntries(_economy, _progression, _factions, _bounties, _nests, auctions)
                        .list(this::openMenu));
        m_nationChoice = _progression.nationDialog()::openPending;
    }

    /**
     * Open the main menu, for the button that goes back to it.
     *
     * @param _player who reads it
     */
    public void openMenu(Player _player)
    {
        m_menu.open(_player);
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
     * Get the kinds of facts that this module records about the others, for the commands of the statistics.
     *
     * @return the types
     */
    public static FactType[] factTypes()
    {
        return Stream.<FactType[]>of(EconomyFactType.values(), ProgressionFactType.values(), InfectionFactType.values(),
                        InjuryFactType.values(), NestFactType.values()).flatMap(Stream::of).toArray(FactType[]::new);
    }

    /**
     * Get the commands of the module. Call it after the start.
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
                new DiscordCommand(m_support.messages()), new SidebarCommand(m_support, m_choices),
                new HubCommand(m_support, m_menu, m_nationChoice), new ModCommand(m_support, m_staffMode),
                new BuildCommand(m_support, m_buildMode, new BuildNotes(m_plugin, m_buildMode, m_support.messages()),
                        m_zoneEditor::list, new ZoneCommand(m_support, m_zones, m_zoneEditor, m_zoneReview).build()),
                new MapCommand(m_support, m_mapLock, m_zones, m_zoneReview, m_updates));
    }
}
