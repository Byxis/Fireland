package fr.byxis.fireland;

import fr.byxis.fireland.analytics.AnalyticsModule;
import fr.byxis.fireland.analytics.AnalyticsPermission;
import fr.byxis.fireland.analytics.AnalyticsSchema;
import fr.byxis.fireland.common.protection.Protections;
import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.core.command.CommandCase;
import fr.byxis.fireland.core.command.CommandCaseListener;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.command.CommandRegistrar;
import fr.byxis.fireland.core.menu.MenuListener;
import fr.byxis.fireland.core.message.Languages;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.Translations;
import fr.byxis.fireland.core.permission.PermissionNode;
import fr.byxis.fireland.core.permission.PermissionRegistrar;
import fr.byxis.fireland.core.persistence.CoreSchema;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.DatabaseConfig;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.player.PlayerDirectoryListener;
import fr.byxis.fireland.core.player.PlayerRepository;
import fr.byxis.fireland.core.session.HeldItems;
import fr.byxis.fireland.core.session.HeldItemsListener;
import fr.byxis.fireland.core.session.SessionListener;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.core.session.WorldSaveListener;
import fr.byxis.fireland.economy.EconomyModule;
import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.EconomySchema;
import fr.byxis.fireland.economy.wallet.VaultEconomy;
import fr.byxis.fireland.faction.FactionModule;
import fr.byxis.fireland.faction.FactionPermission;
import fr.byxis.fireland.faction.FactionSchema;
import fr.byxis.fireland.faction.bounty.BountyModule;
import fr.byxis.fireland.faction.bunker.BunkerAccess;
import fr.byxis.fireland.faction.bunker.BunkerChest;
import fr.byxis.fireland.faction.bunker.BunkerModule;
import fr.byxis.fireland.faction.zone.ZoneModule;
import fr.byxis.fireland.hub.HubModule;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.HubSchema;
import fr.byxis.fireland.hub.moderation.GameModules;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemsModule;
import fr.byxis.fireland.items.ItemsPermission;
import fr.byxis.fireland.link.NestLinkFactory;
import fr.byxis.fireland.link.PlayerFights;
import fr.byxis.fireland.link.StoredPermissions;
import fr.byxis.fireland.link.TradeProgress;
import fr.byxis.fireland.link.WorldLinkFactory;
import fr.byxis.fireland.nest.NestModule;
import fr.byxis.fireland.nest.NestPermission;
import fr.byxis.fireland.nest.NestSchema;
import fr.byxis.fireland.notebook.NotebookModule;
import fr.byxis.fireland.notebook.NotebookSchema;
import fr.byxis.fireland.progression.ProgressionModule;
import fr.byxis.fireland.progression.ProgressionPermission;
import fr.byxis.fireland.progression.ProgressionSchema;
import fr.byxis.fireland.progression.nation.Nation;
import fr.byxis.fireland.survival.SurvivalLinks;
import fr.byxis.fireland.survival.SurvivalModule;
import fr.byxis.fireland.survival.SurvivalPermission;
import fr.byxis.fireland.survival.SurvivalSchema;
import fr.byxis.fireland.trade.TradeLinks;
import fr.byxis.fireland.trade.TradeModule;
import fr.byxis.fireland.trade.TradePermission;
import fr.byxis.fireland.trade.TradeSchema;
import fr.byxis.fireland.trade.shop.Customers;
import fr.byxis.fireland.trade.shop.Side;
import fr.byxis.fireland.world.WorldModule;
import fr.byxis.fireland.world.WorldPermission;
import fr.byxis.fireland.world.WorldSchema;
import java.nio.file.Path;
import java.time.InstantSource;
import java.util.List;
import java.util.stream.Stream;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Create the modules, link the ones that do not know each other, and stop them.
 */
final class Modules
{
    private static final String OLD_TOKENS = "jetonsdb.yml";
    private static final String ESSENTIALS_PLAYERS = "Essentials/userdata";
    private static final double FULL_PRICE = 100;

    private final JavaPlugin m_plugin;
    private final Server m_server;
    private final Database m_database;
    private final PlayerDirectory m_players;
    private final Languages m_languages = new Languages();
    private final Messages m_messages;
    private final Sessions m_sessions;
    private final HeldItems m_heldItems = new HeldItems();
    private ItemsModule m_items;
    private AnalyticsModule m_analytics;
    private EconomyModule m_economy;
    private ProgressionModule m_progression;
    private FactionModule m_factions;
    private SurvivalModule m_survival;
    private WorldModule m_world;
    private NestModule m_nests;
    private ZoneModule m_zones;
    private BunkerModule m_bunkers;
    private BountyModule m_bounties;
    private TradeModule m_trade;
    private NotebookModule m_notebook;
    private HubModule m_hub;
    private PermissionRegistrar m_permissions;

    private Modules(JavaPlugin _plugin, Database _database)
    {
        this.m_plugin = _plugin;
        this.m_server = _plugin.getServer();
        this.m_database = _database;
        this.m_players = new PlayerDirectory(new PlayerRepository(_database));
        this.m_messages = new Messages(
                Translations.load(_plugin.getDataPath(), Modules.class.getClassLoader()), m_languages);
        this.m_sessions = new Sessions(m_server.getPluginManager()::callEvent, _plugin.getLogger());
    }

    /**
     * Connect the database and start every module. If one of them fails, the database is closed.
     *
     * @param _plugin the plugin, with its settings
     * @param _vault  the economy that the other plugins already found
     * @return the modules
     */
    static Modules start(JavaPlugin _plugin, VaultEconomy _vault)
    {
        Database database = Database.connect(
                DatabaseConfig.from(_plugin.getConfig().getConfigurationSection("databases.fireland")));
        try
        {
            migrate(new MigrationRunner(database, _plugin.getLogger()));
            Modules modules = new Modules(_plugin, database);
            modules.startAll(_vault);
            return modules;
        }
        catch (RuntimeException failure)
        {
            database.close();
            throw failure;
        }
    }

    private static void migrate(MigrationRunner _migrations)
    {
        CoreSchema.migrate(_migrations);
        AnalyticsSchema.migrate(_migrations);
        EconomySchema.migrate(_migrations);
        ProgressionSchema.migrate(_migrations);
        SurvivalSchema.migrate(_migrations);
        WorldSchema.migrate(_migrations);
        FactionSchema.migrate(_migrations);
        NestSchema.migrate(_migrations);
        HubSchema.migrate(_migrations);
        TradeSchema.migrate(_migrations);
        NotebookSchema.migrate(_migrations);
    }

    private void startAll(VaultEconomy _vault)
    {
        startCore();
        m_items = new ItemsModule(m_plugin, m_messages);
        m_items.start();
        m_analytics = new AnalyticsModule(m_plugin, m_database, m_messages, m_items.catalog()::identify);
        m_analytics.start();
        startEconomyAndProgression(_vault);
        startSurvival();
        Travels travels = new Travels(m_plugin, m_messages);
        startPlaces(travels);
        startTrade();
        m_notebook = new NotebookModule(m_plugin, m_database, m_messages, m_players, m_sessions, m_world.notes(),
                m_nests.statuses());
        m_notebook.start();
        startHub(travels);
        registerPermissions();
        registerCommands();
    }

    private void startCore()
    {
        register(new PlayerDirectoryListener(m_players, m_plugin.getLogger()));
        register(new SessionListener(m_sessions, m_messages, m_plugin.getLogger()));
        register(new WorldSaveListener(m_sessions, this::saveServer));
        register(new HeldItemsListener(m_heldItems));
        register(new MenuListener(task -> m_server.getScheduler().runTask(m_plugin, task), Player::hasResourcePack));
    }

    private void startEconomyAndProgression(VaultEconomy _vault)
    {
        Path folder = m_plugin.getDataPath();
        StoredPermissions permissions = new StoredPermissions(m_plugin.getLogger());
        m_economy = new EconomyModule(m_plugin, m_database, m_messages, m_players, m_sessions, _vault, permissions::store);
        m_economy.start(folder.resolve(OLD_TOKENS), folder.resolveSibling(ESSENTIALS_PLAYERS));
        m_progression = new ProgressionModule(m_plugin, m_database, m_messages, m_players, m_sessions, m_economy,
                m_items.catalog(), permissions::give, player -> m_survival.infections().isKilling(player));
        m_progression.start();
    }

    private void startTrade()
    {
        Customers customers = new Customers()
        {
            @Override
            public boolean canUse(Player _player, String _shop)
            {
                return m_progression.levels().opens(_player, _shop);
            }

            @Override
            public int pricePercent(Player _player, Side _side)
            {
                return (int) Math.round(m_progression.nations().priceFor(_player, Nation.valueOf(_side.name()), FULL_PRICE));
            }
        };
        StoredPermissions permissions = new StoredPermissions(m_plugin.getLogger());
        m_trade = new TradeModule(m_plugin, m_database, m_messages, m_players, m_sessions, m_items.catalog(), m_economy,
                new TradeLinks(customers, permissions::give));
        m_trade.start();
        register(new TradeProgress(m_progression));
    }

    private void startSurvival()
    {
        PlayerFights fights = new PlayerFights(m_progression.levels()::levelOf,
                (attacker, victim) -> m_factions.factions().areAllies(attacker, victim),
                player -> m_world.isSheltered(player));
        m_survival = new SurvivalModule(m_plugin, m_database, m_messages, m_players, m_sessions, m_items.catalog(),
                new SurvivalLinks(player -> m_nests.isInNest(player), this::connectedTeammatesOf, BunkerChest::isOpenIn,
                        fights));
        m_survival.start();
    }

    private void startPlaces(Travels _travels)
    {
        ItemCatalog items = m_items.catalog();
        Protections protections = startProtections();
        m_world = new WorldModule(m_plugin, m_database, m_messages, m_players, m_sessions, m_economy.wallet(), items,
                WorldLinkFactory.create(protections, _travels, m_progression, items, this::isInCombat, this::isInfected,
                        m_survival::makeNoise));
        m_world.start();
        startFactions(_travels);
        m_nests = new NestModule(m_plugin, m_database, m_messages, m_players, m_sessions, m_economy.tokens(), items,
                _travels, NestLinkFactory.create(protections, m_factions.factions(), m_progression.levels(), m_survival,
                        m_world));
        m_nests.start();
        m_bounties = new BountyModule(m_plugin, m_database, m_factions, m_economy.wallet());
        m_bounties.start();
    }

    private void startFactions(Travels _travels)
    {
        m_factions = new FactionModule(m_plugin, m_database, m_messages, m_players, m_economy.wallet(),
                m_progression.levels());
        m_factions.start();
        m_bunkers = new BunkerModule(m_plugin, m_database, m_factions, m_economy, m_items.catalog(),
                new BunkerAccess(m_world::isInSafeZone, this::isInCombat));
        m_bunkers.start();
        m_zones = new ZoneModule(m_plugin, m_database, m_factions, m_economy.tokens(), m_economy.wallet(),
                m_progression.levels(), _travels, player -> !isInCombat(player) && !isInfected(player));
        m_zones.start();
    }

    private void startHub(Travels _travels)
    {
        m_hub = new HubModule(m_plugin, m_database, m_messages, m_languages, m_players, m_sessions, m_items.catalog());
        m_hub.start(m_analytics.facts(), m_economy, m_progression, m_survival, m_factions, m_bounties, m_nests,
                m_trade);
        m_hub.startBuildMode(m_survival, _travels, m_nests, m_bunkers, m_world, m_zones);
        m_hub.startStaffMode(_travels, new GameModules(m_economy, m_progression, m_survival, m_factions, m_bounties,
                m_bunkers, m_nests, m_world, m_items.catalog(), m_analytics.facts()));
    }

    private Protections startProtections()
    {
        Protections protections = new Protections(m_messages, InstantSource.system());
        register(protections);
        m_server.getScheduler().runTaskTimer(m_plugin, () -> protections.run(m_server.getOnlinePlayers()),
                Protections.PERIOD_TICKS, Protections.PERIOD_TICKS);
        return protections;
    }

    private boolean isInCombat(Player _player)
    {
        return m_survival.isInCombat(_player.getUniqueId());
    }

    private boolean isInfected(Player _player)
    {
        return m_survival.infections().isInfected(_player.getUniqueId());
    }

    private List<Player> connectedTeammatesOf(Player _player)
    {
        return m_factions.factions().membersOf(_player.getUniqueId()).stream()
                .map(m_server::getPlayer)
                .filter(member -> member != null && !member.equals(_player))
                .toList();
    }

    private void registerPermissions()
    {
        m_permissions = new PermissionRegistrar(m_server.getPluginManager());
        Stream<PermissionNode> nodes = Stream.<PermissionNode[]>of(AnalyticsPermission.values(),
                EconomyPermission.values(), ItemsPermission.values(), ProgressionPermission.values(),
                SurvivalPermission.values(), WorldPermission.values(), FactionPermission.values(),
                NestPermission.values(), HubPermission.values(), TradePermission.values()).flatMap(Stream::of);
        m_permissions.register(Stream.concat(nodes, m_bunkers.permissions().stream()).toList());
    }

    private void registerCommands()
    {
        CommandCase commandCase = new CommandCase();
        register(new CommandCaseListener(commandCase));
        CommandRegistrar registrar = new CommandRegistrar(m_plugin, commandCase);
        registrar.register(m_analytics.command(HubModule.factTypes()));
        Stream.<List<? extends CommandProvider>>of(m_economy.commands(), m_survival.commands(), m_world.commands(),
                        m_items.commands(), m_progression.commands(), m_factions.commands(), m_nests.commands(),
                        m_zones.commands(), m_bunkers.commands(), m_hub.commands(), m_trade.commands(),
                        m_notebook.commands())
                .flatMap(List::stream).forEach(registrar::register);
    }

    private void register(Listener _listener)
    {
        m_server.getPluginManager().registerEvents(_listener, m_plugin);
    }

    /**
     * Stop every module and save everything together, then close the database. The order matters: the staff and the groups of
     * the nests go back to their place first, and the inventories are saved once every menu is closed.
     */
    void stop()
    {
        m_hub.stop();
        m_nests.stop();
        m_economy.stop();
        m_survival.stop();
        m_bunkers.stop();
        m_zones.stop();
        m_bounties.stop();
        m_factions.stop();
        m_server.getOnlinePlayers().forEach(Player::closeInventory);
        m_world.stop();
        m_trade.stop();
        m_permissions.unregister();
        saveServer();
        m_sessions.close();
        m_analytics.stop();
        m_database.close();
    }

    private void saveServer()
    {
        m_server.getWorlds().forEach(World::save);
        m_heldItems.saveWith(m_server::savePlayers);
    }
}
