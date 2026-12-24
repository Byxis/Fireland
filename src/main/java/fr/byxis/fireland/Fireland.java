package fr.byxis.fireland;

//import com.sk89q.worldguard.bukkit.WorldGuardPlugin;

import static fr.byxis.fireland.Save.saveAll;
import static fr.byxis.player.items.morphine.FallDamage.hasLegsBroken;
import static fr.byxis.player.packet.PacketFunctions.sendWorldBorderWarningDistancePacket;

import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import fr.byxis.command.*;
import fr.byxis.db.DatabaseManager;
import fr.byxis.event.*;
import fr.byxis.faction.FactionLink;
import fr.byxis.faction.essaim.EssaimManager;
import fr.byxis.faction.essaim.commands.EssaimCommandCompleter;
import fr.byxis.faction.essaim.commands.EssaimCommandManager;
import fr.byxis.faction.zone.ZoneManager;
import fr.byxis.fireland.analytics.AnalyticsModule;
import fr.byxis.fireland.analytics.AnalyticsPermission;
import fr.byxis.fireland.analytics.AnalyticsSchema;
import fr.byxis.fireland.analytics.fact.FactType;
import fr.byxis.fireland.common.protection.Protections;
import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.core.command.CommandCase;
import fr.byxis.fireland.core.command.CommandCaseListener;
import fr.byxis.fireland.core.command.CommandRegistrar;
import fr.byxis.fireland.core.menu.MenuListener;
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
import fr.byxis.fireland.faction.bunker.BunkerAccess;
import fr.byxis.fireland.faction.bunker.BunkerModule;
import fr.byxis.fireland.items.ItemsModule;
import fr.byxis.fireland.items.ItemsPermission;
import fr.byxis.fireland.link.WorldLinkFactory;
import fr.byxis.fireland.progression.ProgressionModule;
import fr.byxis.fireland.progression.ProgressionPermission;
import fr.byxis.fireland.progression.ProgressionSchema;
import fr.byxis.fireland.survival.SurvivalModule;
import fr.byxis.fireland.survival.SurvivalPermission;
import fr.byxis.fireland.survival.SurvivalSchema;
import fr.byxis.fireland.survival.equipment.EquipmentLinks;
import fr.byxis.fireland.restart.RestartManager;
import fr.byxis.fireland.statistics.EconomyFactListener;
import fr.byxis.fireland.statistics.EconomyFactType;
import fr.byxis.fireland.statistics.InfectionFactListener;
import fr.byxis.fireland.statistics.InfectionFactType;
import fr.byxis.fireland.utilities.InGameUtilities;
import fr.byxis.fireland.utilities.PermissionUtilities;
import fr.byxis.fireland.utilities.WorldUtilities;
import fr.byxis.fireland.world.WorldModule;
import fr.byxis.fireland.world.WorldPermission;
import fr.byxis.fireland.world.WorldSchema;
import fr.byxis.player.PlayerAddonsEnabler;
import fr.byxis.player.discretion.*;
import fr.byxis.player.intendant.IntendantCommand;
import fr.byxis.player.intendant.Manager;
import fr.byxis.player.items.RepairKit;
import fr.byxis.player.items.morphine.FallDamage;
import fr.byxis.player.packet.PacketFunctions;
import fr.byxis.player.pvpmanager.PvPManager;
import fr.byxis.player.shop.ShopCommandManager;
import fr.byxis.player.shop.ShopEventManager;
import fr.byxis.player.workshop.WorkshopManager;
import fr.byxis.player.workshop.WorkshopManagerEvent;
import fr.byxis.player.workshop.WorkshopManagerTabCompleter;
import java.time.InstantSource;
import java.util.List;
import java.util.stream.Stream;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.fusesource.jansi.Ansi;

public class Fireland extends JavaPlugin
{
    private static final String ESSENTIALS_PLAYERS = "Essentials/userdata";

    private static EconomyModule economy;
    private static ProgressionModule progression;
    private static SurvivalModule survival;
    private static WorldModule world;
    private static FactionModule factions;
    private static Messages messages;
    private final VaultEconomy vaultEconomy = new VaultEconomy();

    private ConfigManager cfgm;


    private Database database;
    private Sessions sessions;
    private DatabaseManager databaseManager;

    private ProtocolManager protocolManager;
    private HashMapManager hashMapManager;
    private ZoneManager zoneManager;
    private EssaimManager essaimManager;
    private BunkerModule bunkers;
    private PermissionUtilities permissionUtilities;
    private PlayerAddonsEnabler playerAddonsEnabler;

    private DiscretionManager discretionManager;
    private AnalyticsModule analytics;
    private PermissionRegistrar permissions;

    @SuppressWarnings("ConstantConditions")
    public void enableCommand()
    {
        getCommand("fireland").setExecutor(new FirelandCommand(this));
        getCommand("speedfly").setExecutor(new SpeedFly());
        getCommand("shop").setExecutor(new ShopCommandManager(this));
        getCommand("shop").setTabCompleter(new ShopCommandManager(this));
        getCommand("rename").setExecutor(new Rename());
        getCommand("rally").setExecutor(new RallyCommand(this, discretionManager));
        getCommand("stack").setExecutor(new Stack());
        getCommand("n").setExecutor(new NightVision());
        getCommand("workshop").setExecutor(new WorkshopManager(this));
        getCommand("workshop").setTabCompleter(new WorkshopManagerTabCompleter(this));
        getCommand("intendant").setExecutor(new IntendantCommand(this));

        getCommand("essaim").setExecutor(new EssaimCommandManager(this, this.essaimManager));
        getCommand("essaim").setTabCompleter(new EssaimCommandCompleter(this));
    }

    private void enableEvent()
    {
        getServer().getPluginManager().registerEvents(new UtilitaryMerchantHandler(this), this);
        getServer().getPluginManager().registerEvents(new VillagerInteraction(), this);
        getServer().getPluginManager().registerEvents(new FallDamage(this), this);
        getServer().getPluginManager().registerEvents(new ZombieDetectionListener(discretionManager), this);
        getServer().getPluginManager().registerEvents(new DiscretionEventListener(this, discretionManager), this);
        getServer().getPluginManager().registerEvents(new ChatListener(), this);
        getServer().getPluginManager().registerEvents(new TimeAlive(this), this);
        getServer().getPluginManager().registerEvents(new PlayerManager(this), this);
        getServer().getPluginManager().registerEvents(new WorkshopManagerEvent(this), this);
        getServer().getPluginManager().registerEvents(new ShopEventManager(this), this);
        FactionLink factionLink = new FactionLink(this);
        factionLink.addButtons(factions.menu());
        getServer().getPluginManager().registerEvents(factionLink, this);
        getServer().getPluginManager().registerEvents(new Manager(this), this);
        getServer().getPluginManager().registerEvents(new InGameUtilities(this), this);
        zoneManager.registerEvents();
    }

    private void saveServer()
    {
        getServer().getWorlds().forEach(World::save);
        getServer().savePlayers();
    }

    private void enableCore()
    {
        database = Database.connect(DatabaseConfig.from(getConfig().getConfigurationSection("databases.fireland")));
        MigrationRunner migrations = new MigrationRunner(database, getLogger());
        CoreSchema.migrate(migrations);
        AnalyticsSchema.migrate(migrations);
        EconomySchema.migrate(migrations);
        ProgressionSchema.migrate(migrations);
        SurvivalSchema.migrate(migrations);
        WorldSchema.migrate(migrations);
        FactionSchema.migrate(migrations);
        FactionLink.migrate(migrations);
        databaseManager = new DatabaseManager(database);

        PlayerDirectory players = new PlayerDirectory(new PlayerRepository(database));
        messages = new Messages(Translations.load(getDataPath(), getClassLoader()));
        sessions = new Sessions(getServer().getPluginManager()::callEvent, getLogger());

        registerCoreListeners(
                new PlayerDirectoryListener(players, getLogger()),
                new SessionListener(sessions, messages, getLogger()),
                new WorldSaveListener(sessions, this::saveServer),
                new MenuListener(task -> getServer().getScheduler().runTask(this, task)));
        ItemsModule items = new ItemsModule(this, messages);
        items.start();
        analytics = new AnalyticsModule(this, database, messages, items.catalog()::identify);
        analytics.start();
        economy = new EconomyModule(this, database, messages, players, sessions, vaultEconomy,
                PermissionUtilities::storePermission);
        economy.start(getDataPath().resolve("jetonsdb.yml"), getDataPath().resolveSibling(ESSENTIALS_PLAYERS));
        registerCoreListeners(new EconomyFactListener(analytics.facts()),
                new InfectionFactListener(analytics.facts()), new RepairKit(items.catalog()));
        progression = new ProgressionModule(this, database, messages, players, sessions, economy, items.catalog(),
                PermissionUtilities::addPermission,
                player -> survival.infections().isKilling(player));
        progression.start();
        survival = new SurvivalModule(this, database, messages, players, sessions, items.catalog(),
                new EquipmentLinks(player -> "essaim".equals(player.getWorld().getName()), this::connectedTeammatesOf));
        survival.start(PacketFunctions::sendWorldBorderWarningDistancePacket);
        Protections protections = new Protections(messages, InstantSource.system());
        registerCoreListeners(protections);
        getServer().getScheduler().runTaskTimer(this, () -> protections.run(getServer().getOnlinePlayers()),
                Protections.PERIOD_TICKS, Protections.PERIOD_TICKS);
        world = new WorldModule(this, database, messages, players, sessions, economy.wallet(), items.catalog(),
                WorldLinkFactory.create(protections, new Travels(this, messages), progression, items.catalog(),
                        player -> survival.infections().isInfected(player.getUniqueId())));
        world.start();

        factions = new FactionModule(this, database, messages, players, economy.wallet(), progression.levels());
        factions.start();
        bunkers = new BunkerModule(this, database, factions, economy, items.catalog(),
                new BunkerAccess(world::isInSafeZone, PvPManager::isOnTimer));
        bunkers.start();

        permissions = new PermissionRegistrar(getServer().getPluginManager());
        Stream<PermissionNode> nodes = Stream.<PermissionNode[]>of(AnalyticsPermission.values(),
                EconomyPermission.values(), ItemsPermission.values(), ProgressionPermission.values(),
                SurvivalPermission.values(), WorldPermission.values(), FactionPermission.values()).flatMap(Stream::of);
        permissions.register(Stream.concat(nodes, bunkers.permissions().stream()).toList());
        CommandCase commandCase = new CommandCase();
        registerCoreListeners(new CommandCaseListener(commandCase));
        CommandRegistrar commands = new CommandRegistrar(this, commandCase);
        commands.register(new DiscordCommand(messages));
        commands.register(analytics.command(Stream.<FactType[]>of(EconomyFactType.values(), InfectionFactType.values())
                .flatMap(Stream::of).toArray(FactType[]::new)));
        economy.commands().forEach(commands::register);
        survival.commands().forEach(commands::register);
        world.commands().forEach(commands::register);
        items.commands().forEach(commands::register);
        progression.commands().forEach(commands::register);
        factions.commands().forEach(commands::register);
        bunkers.commands().forEach(commands::register);
    }

    private List<Player> connectedTeammatesOf(Player _player)
    {
        return factions.factions().membersOf(_player.getUniqueId()).stream()
                .map(getServer()::getPlayer)
                .filter(member -> member != null && !member.equals(_player))
                .toList();
    }

    private void registerCoreListeners(Listener... _listeners)
    {
        for (Listener listener : _listeners)
        {
            getServer().getPluginManager().registerEvents(listener, this);
        }
    }

    /**
     * Announce the economy before the other plugins start, because they look for it only once.
     */
    @Override
    public void onLoad()
    {
        getServer().getServicesManager().register(Economy.class, vaultEconomy, this, ServicePriority.Highest);
    }

    public void onEnable()
    {
        getLogger().info(Ansi.ansi().fg(Ansi.Color.GREEN).toString() + "================================");
        getLogger().info(" ");
        getLogger().info(" ");
        getLogger().info(Ansi.ansi().fg(Ansi.Color.GREEN).toString() + "   Fireland is now enabled !");
        getLogger().info(" ");
        getLogger().info(" ");
        getLogger().info(Ansi.ansi().fg(Ansi.Color.GREEN).toString() + "-");
        getLogger().info(" ");

        loadConfigManager();
        saveDefaultConfig();
        enableCore();
        hashMapManager = new HashMapManager(this);

        protocolManager = ProtocolLibrary.getProtocolManager();

        discretionManager = new DiscretionManager(this);

        zoneManager = new ZoneManager(this);
        this.essaimManager = new EssaimManager(this);
        permissionUtilities = new PermissionUtilities(this);
        playerAddonsEnabler = new PlayerAddonsEnabler(this);

        enableCommand();
        enableEvent();

        restartManager = new RestartManager(this);

        // changeItemsStackSize();

        new BukkitRunnable()
        {
            @Override
            public void run()
            {
                for (Player p : getServer().getOnlinePlayers())
                {
                    if (p.getGameMode().equals(GameMode.SURVIVAL) || p.getGameMode().equals(GameMode.ADVENTURE))
                    {

                        if (hasLegsBroken(p))
                        {
                            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 30, 3, false, false));
                            p.damage(0.00001f);
                        }
                    }

                }
            }
        }.runTaskTimer(this, 0, 40);

        new BukkitRunnable()
        {
            @Override
            public void run()
            {
                for (Player p : getServer().getOnlinePlayers())
                {

                    if (!(p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR))
                    {
                        playTimePlayerAdd(p);
                    }
                    if (p.getGameMode().equals(GameMode.SURVIVAL) || p.getGameMode().equals(GameMode.ADVENTURE))
                    {
                        if (p.getHealth() < 7)
                        {
                            InGameUtilities.playPlayerSound(p, "entity.player.heartbeat", SoundCategory.MASTER,
                                    (float) ((7 - p.getHealth()) / 7), 1);

                            final double borderDistance = 10 * WorldUtilities.getWorldBorderDistance(p.getLocation(),
                                    Bukkit.getWorld(p.getLocation().getWorld().getName()).getWorldBorder().getCenter());
                            if (!survival.infections().isInfected(p.getUniqueId()))
                            {
                                sendWorldBorderWarningDistancePacket(p, (float) ((7 - p.getHealth()) / 7), borderDistance);
                            }
                        }
                        else
                        {
                            if (!survival.infections().isInfected(p.getUniqueId()))
                            {
                                sendWorldBorderWarningDistancePacket(p, 0);
                            }
                        }
                    }
                    else
                    {
                        sendWorldBorderWarningDistancePacket(p, 0);
                    }
                }
            }

        }.runTaskTimer(this, 0, 20);
        cfgm.savePlayerDB();
        new BukkitRunnable()
        {

            private Player byxis = Bukkit.getPlayer("Byxis_");
            private Player fyrelix = Bukkit.getPlayer("Fyrelix");
            @Override
            public void run()
            {
                if (byxis != null && byxis.isOnline())
                {
                    boost(byxis);
                }
                if (fyrelix != null && fyrelix.isOnline())
                {
                    boost(fyrelix);
                }
                if (byxis == null)
                {
                    byxis = Bukkit.getPlayer("Byxis_");
                }
                if (fyrelix == null)
                {
                    fyrelix = Bukkit.getPlayer("Fyrelix");
                }
            }
        }.runTaskTimer(this, 0, 1);
        getLogger().info(" ");
        getLogger().info(Ansi.ansi().fg(Ansi.Color.GREEN).toString() + "================================");
    }

    public void onDisable()
    {
        if (economy == null)
        {
            return;
        }
        economy.stop();
        survival.stop();
        if (bunkers != null)
        {
            bunkers.stop();
        }
        if (factions != null)
        {
            factions.stop();
        }
        for (Player p : Bukkit.getOnlinePlayers())
        {
            p.closeInventory();
        }
        saveAll(this);
        getLogger().info(Ansi.ansi().fg(Ansi.Color.RED).toString() + "================================");
        getLogger().info(" ");
        getLogger().info(" ");
        getLogger().info(" ");
        getLogger().info(Ansi.ansi().fg(Ansi.Color.RED).toString() + "   Fireland is now disabled !");
        getLogger().info(" ");
        getLogger().info(" ");
        getLogger().info(" ");
        getLogger().info(Ansi.ansi().fg(Ansi.Color.RED).toString() + "================================");

        world.stop();
        permissions.unregister();
        saveServer();
        sessions.close();
        analytics.stop();
        database.close();
    }

    /*
     * void moveNextTick(Entity ent, Location loc) {
     * ent.setVelocity(loc.subtract(ent.getLocation()).toVector()); }
     */

    public DatabaseManager getDatabaseManager()
    {
        return databaseManager;
    }

    public void loadConfigManager()
    {
        cfgm = new ConfigManager();
        cfgm.setup();
    }

    /*
     * public WorldGuardPlugin getWorldGuard() { Plugin plugin =
     * this.getServer().getPluginManager().getPlugin("WorldGuard"); if(!(plugin
     * instanceof WorldGuardPlugin)) { return null; } return (WorldGuardPlugin)
     * plugin; }
     */

    private void playTimePlayerAdd(Player p)
    {
        cfgm.getPlayerDB().set("playtime." + p.getUniqueId(), cfgm.getPlayerDB().getInt("playtime." + p.getUniqueId()) + 1);
    }

    /*
     * private void playBorderPackets(Player p, boolean warn) { PacketContainer
     * packet = protocolManager.createPacket(PacketType.Play.Server.WORLD_BORDER);
     * packet.getWorldBorderActions().writeDefaults(); packet.getDoubles().write(0,
     * 29999984D); protocolManager.broadcastServerPacket(packet, p, false); }
     */

    private void boost(Player p)
    {
        if (!(p.getName().equalsIgnoreCase("Byxis_") || p.getName().equalsIgnoreCase("Fyrelix")) || p.getInventory().getChestplate() == null
                || p.getInventory().getChestplate().getType() != Material.ELYTRA || p.getItemInHand().getType() != Material.AIR)
        {
            return;
        }
        if (p.isGliding())
        {
            Vector d = p.getLocation().getDirection();
            Vector v = p.getVelocity();
            if (p.isSneaking())
            {
                v.add(d.multiply(0.1));
            }
            else
            {
                v.add(d.multiply(0.01));
            }
            p.setVelocity(v);
        }

    }

    /*--  GETTERS  --*/
    public ProtocolManager getProtocolManager()
    {
        return protocolManager;
    }

    public ZoneManager getZoneManager()
    {
        return zoneManager;
    }

    public EssaimManager getEssaimManager()
    {
        return essaimManager;
    }

    public HashMapManager getHashMapManager()
    {
        return hashMapManager;
    }

    public ConfigManager getCfgm()
    {
        return cfgm;
    }

    public static Messages getMessages()
    {
        return messages;
    }

    public static EconomyModule getEconomy()
    {
        return economy;
    }

    /**
     * Get the levels, the nations and the quests.
     *
     * @return the module
     */
    public static ProgressionModule getProgression()
    {
        return progression;
    }

    public static SurvivalModule getSurvival()
    {
        return survival;
    }

    /**
     * Get the places of the map.
     *
     * @return the module
     */
    public static WorldModule getWorld()
    {
        return world;
    }

    /**
     * Get the factions.
     *
     * @return the module
     */
    public static FactionModule getFactions()
    {
        return factions;
    }

    public PlayerAddonsEnabler getPlayerAddonsEnabler()
    {
        return playerAddonsEnabler;
    }

    private RestartManager restartManager;

    public DiscretionManager getDiscretionManager()
    {
        return discretionManager;
    }

}