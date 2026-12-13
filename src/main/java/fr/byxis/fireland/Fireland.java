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
import fr.byxis.faction.bunker.BunkerManager;
import fr.byxis.faction.essaim.EssaimManager;
import fr.byxis.faction.essaim.commands.EssaimCommandCompleter;
import fr.byxis.faction.essaim.commands.EssaimCommandManager;
import fr.byxis.faction.faction.FactionEvent;
import fr.byxis.faction.faction.FactionManager;
import fr.byxis.faction.faction.FactionManagerTabCompleter;
import fr.byxis.faction.faction.FactionPvp;
import fr.byxis.faction.zone.ZoneManager;
import fr.byxis.fireland.analytics.AnalyticsModule;
import fr.byxis.fireland.analytics.AnalyticsPermission;
import fr.byxis.fireland.analytics.AnalyticsSchema;
import fr.byxis.fireland.core.command.CommandRegistrar;
import fr.byxis.fireland.core.item.CustomItemProvider;
import fr.byxis.fireland.core.item.ItemCatalog;
import fr.byxis.fireland.core.item.ItemFile;
import fr.byxis.fireland.core.item.WeaponItemProvider;
import fr.byxis.fireland.core.item.WeaponMechanicsFactory;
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
import fr.byxis.fireland.loot.LootCommand;
import fr.byxis.fireland.restart.RestartManager;
import fr.byxis.fireland.utilities.InGameUtilities;
import fr.byxis.fireland.utilities.PermissionUtilities;
import fr.byxis.fireland.utilities.WorldUtilities;
import fr.byxis.jeton.FactureCommand;
import fr.byxis.jeton.JetonManager;
import fr.byxis.jeton.JetonsCommandManager;
import fr.byxis.player.PlayerAddonsEnabler;
import fr.byxis.player.PlayerDeath;
import fr.byxis.player.bank.Bank;
import fr.byxis.player.bank.BankCommandTabCompleter;
import fr.byxis.player.booster.BoosterCommandCompleter;
import fr.byxis.player.booster.BoosterManager;
import fr.byxis.player.discretion.*;
import fr.byxis.player.intendant.IntendantCommand;
import fr.byxis.player.intendant.Manager;
import fr.byxis.player.items.infection.Mask;
import fr.byxis.player.items.morphine.FallDamage;
import fr.byxis.player.items.water.Thirst;
import fr.byxis.player.shop.ShopCommandManager;
import fr.byxis.player.shop.ShopEventManager;
import fr.byxis.player.workshop.WorkshopManager;
import fr.byxis.player.workshop.WorkshopManagerEvent;
import fr.byxis.player.workshop.WorkshopManagerTabCompleter;
import fr.byxis.storage.StorageEvent;
import java.util.Date;
import java.util.List;
import java.util.stream.Stream;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.fusesource.jansi.Ansi;

public class Fireland extends JavaPlugin
{

    private boolean night = false;
    private boolean day = true;
    private boolean moonPhase = true;

    private static Economy eco;

    private ConfigManager cfgm;

    private static final long SESSION_SAVE_TICKS = 5 * 60 * 20;
    private static final long ITEM_CHECK_TICKS = 60 * 20L;

    private Database database;
    private Sessions sessions;
    private DatabaseManager databaseManager;

    private ProtocolManager protocolManager;
    private HashMapManager hashMapManager;
    private ZoneManager zoneManager;
    private EssaimManager essaimManager;
    private BunkerManager bunkerManager;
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
        getCommand("heliport").setExecutor(new Menu(this));
        getCommand("shop").setExecutor(new ShopCommandManager(this));
        getCommand("shop").setTabCompleter(new ShopCommandManager(this));
        getCommand("rename").setExecutor(new Rename());
        getCommand("rally").setExecutor(new RallyCommand(this, discretionManager));
        getCommand("stack").setExecutor(new Stack());
        getCommand("bank").setExecutor(new Bank(this));
        getCommand("bank").setTabCompleter(new BankCommandTabCompleter(this));
        getCommand("ambientsound").setExecutor(new AmbientSound(this));
        getCommand("n").setExecutor(new NightVision());
        getCommand("faction").setExecutor(new FactionManager(this));
        getCommand("faction").setTabCompleter(new FactionManagerTabCompleter());
        getCommand("jeton").setExecutor(new JetonsCommandManager(this));
        getCommand("jeton").setTabCompleter(new JetonsCommandManager(this));
        getCommand("facture").setExecutor(new FactureCommand(this));
        getCommand("facture").setTabCompleter(new FactureCommand(this));
        getCommand("workshop").setExecutor(new WorkshopManager(this));
        getCommand("workshop").setTabCompleter(new WorkshopManagerTabCompleter(this));
        getCommand("intendant").setExecutor(new IntendantCommand(this));
        getCommand("booster").setExecutor(new BoosterManager(this));
        getCommand("booster").setTabCompleter(new BoosterCommandCompleter(this));

        getCommand("essaim").setExecutor(new EssaimCommandManager(this, this.essaimManager));
        getCommand("essaim").setTabCompleter(new EssaimCommandCompleter(this));
    }

    private void enableEvent()
    {
        getServer().getPluginManager().registerEvents(new WorldGeneration(), this);
        getServer().getPluginManager().registerEvents(new Menu(this), this);
        getServer().getPluginManager().registerEvents(new DoorPass(this), this);
        getServer().getPluginManager().registerEvents(new UtilitaryMerchantHandler(this), this);
        getServer().getPluginManager().registerEvents(new Bank(this), this);
        getServer().getPluginManager().registerEvents(new PreventCrafting(), this);
        getServer().getPluginManager().registerEvents(new VillagerInteraction(), this);
        getServer().getPluginManager().registerEvents(new PlayerDeath(this), this);
        getServer().getPluginManager().registerEvents(new FallDamage(this), this);
        getServer().getPluginManager().registerEvents(new ZombieDetectionListener(discretionManager), this);
        getServer().getPluginManager().registerEvents(new DiscretionEventListener(this, discretionManager), this);
        getServer().getPluginManager().registerEvents(new AmbientSound(this), this);
        getServer().getPluginManager().registerEvents(new SilverfishSilent(), this);
        getServer().getPluginManager().registerEvents(new InteractionManager(), this);
        getServer().getPluginManager().registerEvents(new Stairs(this), this);
        getServer().getPluginManager().registerEvents(new ChatListener(), this);
        getServer().getPluginManager().registerEvents(new TimeAlive(this), this);
        getServer().getPluginManager().registerEvents(new WorldGuardEvent(this), this);
        getServer().getPluginManager().registerEvents(new CobwebDamage(), this);
        getServer().getPluginManager().registerEvents(new Join(this), this);
        getServer().getPluginManager().registerEvents(new FactionPvp(this), this);
        getServer().getPluginManager().registerEvents(new PlayerManager(this), this);
        getServer().getPluginManager().registerEvents(new JetonsCommandManager(this), this);
        getServer().getPluginManager().registerEvents(new WorkshopManagerEvent(this), this);
        getServer().getPluginManager().registerEvents(new EntitySpawn(), this);
        getServer().getPluginManager().registerEvents(new ShopEventManager(this), this);
        getServer().getPluginManager().registerEvents(new FactionEvent(this), this);
        getServer().getPluginManager().registerEvents(new SaveEvent(this), this);
        getServer().getPluginManager().registerEvents(new Manager(this), this);
        getServer().getPluginManager().registerEvents(new BoosterManager(this), this);
        getServer().getPluginManager().registerEvents(new InGameUtilities(this), this);
        getServer().getPluginManager().registerEvents(new StorageEvent(this), this);
        zoneManager.registerEvents();
    }

    private void enableCore()
    {
        database = Database.connect(DatabaseConfig.from(getConfig().getConfigurationSection("databases.fireland")));
        MigrationRunner migrations = new MigrationRunner(database, getLogger());
        CoreSchema.migrate(migrations);
        AnalyticsSchema.migrate(migrations);
        databaseManager = new DatabaseManager(database);

        PlayerDirectory players = new PlayerDirectory(new PlayerRepository(database));
        Messages messages = new Messages(Translations.load(getDataPath(), getClassLoader()));
        sessions = new Sessions(getLogger());
        getServer().getScheduler().runTaskTimer(this, sessions::saveAll, SESSION_SAVE_TICKS, SESSION_SAVE_TICKS);

        registerCoreListeners(
                new PlayerDirectoryListener(players, getLogger()),
                new SessionListener(sessions, messages, getLogger()),
                new MenuListener(task -> getServer().getScheduler().runTask(this, task)));
        analytics = new AnalyticsModule(this, database, messages);
        analytics.start();

        permissions = new PermissionRegistrar(getServer().getPluginManager());
        permissions.register(Stream.<PermissionNode[]>of(AnalyticsPermission.values(), PluginPermission.values())
                .flatMap(Stream::of).toList());
        CommandRegistrar commands = new CommandRegistrar(this);
        commands.register(new DiscordCommand(messages));
        commands.register(analytics.command());
        ItemCatalog catalog = loadItems();
        if (getServer().getPluginManager().isPluginEnabled("PhatLoots"))
        {
            commands.register(new LootCommand(catalog, messages));
        }
    }

    /**
     * Load the items. They are all created once after a minute, so a title that WeaponMechanics does not know is seen
     * before a player needs it. WeaponMechanics reads its files a few seconds after the start, without announcing it.
     *
     * @return the items
     */
    private ItemCatalog loadItems()
    {
        ItemFile file = ItemFile.load(getDataPath(), getClassLoader());
        ItemCatalog catalog = new ItemCatalog(file.categories(), List.of(
                new CustomItemProvider(file.customItems(), getLogger()),
                new WeaponItemProvider(file.mechanicsItems(), new WeaponMechanicsFactory(getServer().getPluginManager()))));
        getServer().getScheduler().runTaskLater(this, () -> reportBrokenItems(catalog), ITEM_CHECK_TICKS);
        return catalog;
    }

    private void reportBrokenItems(ItemCatalog _catalog)
    {
        List<String> broken = _catalog.findBroken();
        if (!broken.isEmpty())
        {
            getLogger().severe("These items of items.yml do not work with WeaponMechanics: " + broken);
        }
    }

    private void registerCoreListeners(Listener... _listeners)
    {
        for (Listener listener : _listeners)
        {
            getServer().getPluginManager().registerEvents(listener, this);
        }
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

        new JetonManager(this);
        zoneManager = new ZoneManager(this);
        this.essaimManager = new EssaimManager(this);
        bunkerManager = new BunkerManager(this);
        permissionUtilities = new PermissionUtilities(this);
        playerAddonsEnabler = new PlayerAddonsEnabler(this);
        final AmbientSound ambientSoundClass;

        final Thirst thirst = null;
        ambientSoundClass = new AmbientSound(this);

        enableCommand();
        enableEvent();

        restartManager = new RestartManager(this);

        // changeItemsStackSize();
        new BukkitRunnable()
        {

            @Override
            public void run()
            {
                dateListener();
            }
        }.runTaskTimer(this, 0, 20 * 60 * 60);

        if (!setupEconomy())
        {
            getLogger().info(ChatColor.RED + "You must have vault !");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        final FileConfiguration playerDBConfig = cfgm.getPlayerDB();

        new BukkitRunnable()
        {
            @Override
            public void run()
            {
                ambientSoundClass.playSound();
            }
        }.runTaskTimer(this, 0, 2000);

        new BukkitRunnable()
        {
            @Override
            public void run()
            {
                if (hashMapManager.getBooster() != null
                        && hashMapManager.getBooster().getFinished().before(new Date(System.currentTimeMillis())))
                {
                    hashMapManager.setBooster(null);
                }
                for (Player p : getServer().getOnlinePlayers())
                {
                    if (p.getGameMode().equals(GameMode.SURVIVAL) || p.getGameMode().equals(GameMode.ADVENTURE))
                    {

                        double thirst = playerDBConfig.getDouble("thirst." + p.getUniqueId());
                        if (thirst * 0.01f >= 1)
                        {
                            p.setExp(1);
                        }
                        else if (thirst * 0.01f <= 0)
                        {
                            p.setExp(0);
                        }
                        else
                        {
                            p.setExp((float) thirst * 0.01f);
                        }

                        if (p.isClimbing() || p.isSprinting() || p.isSwimming())
                        {
                            if (!((Entity) p).isOnGround())
                            {
                                playerDBConfig.set("thirst." + p.getUniqueId(), thirst - 0.4);
                                cfgm.savePlayerDB();
                            }
                            else
                            {
                                playerDBConfig.set("thirst." + p.getUniqueId(), thirst - 0.2);
                                cfgm.savePlayerDB();
                            }
                        }

                        if (thirst <= 0f)
                        {
                            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 80, 0, false, false));
                            if (p.getHealth() > 1)
                            {
                                p.damage(1);
                            }
                        }

                        if (hasLegsBroken(p))
                        {
                            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 30, 3, false, false));
                            p.damage(0.00001f);
                        }

                        Mask.addEffects(p);
                    }

                }
                Server server = getServer();
                World world = server.getWorld("world");
                long time = 0;
                if (world != null)
                {
                    time = world.getTime();
                }
                long days = 0;
                if (world != null)
                {
                    days = world.getFullTime() / 24000;
                }
                long phase = days % 8;

                if (time > 12500 && time < 23000 && !day)
                {
                    if (phase == 0 && moonPhase)
                    {
                        moonPhase = false;
                        if (!getServer().getOnlinePlayers().isEmpty())
                        {
                            InGameUtilities.playEveryoneTitleExcept("", "§4§lLa lune de sang se lève !", 20, 100, 20,
                                    Bukkit.getWorld("essaim"));
                            InGameUtilities.playEveryoneSoundExcept("gun.hud.bloodmoon", SoundCategory.WEATHER, 1, 1,
                                    Bukkit.getWorld("essaim"));
                            InGameUtilities.playEveryoneSoundExcept("gun.hud.cryofunheard", SoundCategory.WEATHER, 1, 1,
                                    Bukkit.getWorld("essaim"));

                        }

                    }
                    else if (phase != 0)
                    {
                        moonPhase = true;
                        if (!getServer().getOnlinePlayers().isEmpty())
                        {
                            InGameUtilities.playEveryoneTitleExcept("", "§cLa nuit se lève !", 20, 100, 20, Bukkit.getWorld("essaim"));
                            InGameUtilities.playEveryoneSoundExcept("gun.hud.inception", SoundCategory.WEATHER, 1, 1,
                                    Bukkit.getWorld("essaim"));
                        }
                        night = false;
                        day = true;
                    }
                }

                if ((time > 23000 && day) || (time > 0 && time < 12500 && day))
                {
                    night = true;
                    day = false;
                    if (!getServer().getOnlinePlayers().isEmpty())
                    {
                        InGameUtilities.playEveryoneSoundExcept("gun.hud.night_passed", SoundCategory.WEATHER, 1, 1,
                                Bukkit.getWorld("essaim"));
                        InGameUtilities.playEveryoneTitleExcept("", "§6Le soleil se lève !", 20, 100, 20, Bukkit.getWorld("essaim"));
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
                    if (p.getGameMode().equals(GameMode.SURVIVAL) || p.getGameMode().equals(GameMode.ADVENTURE))
                    {

                        float thirst = (float) playerDBConfig.getDouble("thirst." + p.getUniqueId());

                        if (thirst <= 0f)
                        {
                            p.sendMessage("§8Vous avez soif !");
                        }
                    }

                }

            }
        }.runTaskTimer(this, 0, 400);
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
                        CobwebDamage.damagePlayerInCobweb(p);
                        if (p.getHealth() < 7)
                        {
                            InGameUtilities.playPlayerSound(p, "entity.player.heartbeat", SoundCategory.MASTER,
                                    (float) ((7 - p.getHealth()) / 7), 1);

                            final double borderDistance = 10 * WorldUtilities.getWorldBorderDistance(p.getLocation(),
                                    Bukkit.getWorld(p.getLocation().getWorld().getName()).getWorldBorder().getCenter());
                            if (!playerAddonsEnabler.getItemEnabler().getInfectionManager().isInfected(p))
                            {
                                sendWorldBorderWarningDistancePacket(p, (float) ((7 - p.getHealth()) / 7), borderDistance);
                            }
                        }
                        else
                        {
                            if (!playerAddonsEnabler.getItemEnabler().getInfectionManager().isInfected(p))
                            {
                                sendWorldBorderWarningDistancePacket(p, 0);
                            }
                        }

                        int safezone = cfgm.getPlayerDB().getInt("safezone." + p.getUniqueId() + ".time");

                        if (safezone > 0)
                        {
                            cfgm.getPlayerDB().set("safezone." + p.getUniqueId() + ".time", (safezone - 1));
                            cfgm.savePlayerDB();
                            if (safezone % 15 == 0 && safezone != 30)
                            {
                                p.sendTitle("", "§cIl vous reste " + safezone + " secondes d'invincibilité");
                            }
                        }
                        else
                        {
                            if (safezone == 0)
                            {
                                p.sendMessage("§4Vous n'êtes plus invincible !");
                                cfgm.getPlayerDB().set("safezone." + p.getUniqueId() + ".time", -1);
                                p.setInvulnerable(false);
                                cfgm.savePlayerDB();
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
        for (Player p : Bukkit.getOnlinePlayers())
        {
            p.closeInventory();
        }
        saveAll(this);
        hashMapManager.saveBooster();
        getLogger().info(Ansi.ansi().fg(Ansi.Color.RED).toString() + "================================");
        getLogger().info(" ");
        getLogger().info(" ");
        getLogger().info(" ");
        getLogger().info(Ansi.ansi().fg(Ansi.Color.RED).toString() + "   Fireland is now disabled !");
        getLogger().info(" ");
        getLogger().info(" ");
        getLogger().info(" ");
        getLogger().info(Ansi.ansi().fg(Ansi.Color.RED).toString() + "================================");

        permissions.unregister();
        sessions.close();
        analytics.stop();
        database.close();
    }

    /*
     * void moveNextTick(Entity ent, Location loc) {
     * ent.setVelocity(loc.subtract(ent.getLocation()).toVector()); }
     */

    public void dateListener()
    {
        Date now = new Date();
        @SuppressWarnings("deprecation")
        int today = now.getDate();
        int old = cfgm.getEnderchest().getInt("date");

        if (today != old)
        {
            cfgm.getEnderchest().set("date", today);
            cfgm.saveEnderchest();
            if (cfgm.getEnderchest().get("stockage") != null)
            {
                for (String s : cfgm.getEnderchest().getConfigurationSection("stockage").getKeys(true))
                {
                    if (cfgm.getEnderchest().getInt("stockage." + s + ".money") > 0)
                    {
                        if (cfgm.getEnderchest().getInt("stockage." + s + ".money") <= 50)
                        {
                            cfgm.getEnderchest().set("stockage." + s + ".money", 0);
                        }
                        else
                        {
                            cfgm.getEnderchest().set("stockage." + s + ".money", cfgm.getEnderchest().getInt("bank." + s + ".money") - 50);
                        }
                    }
                    else
                    {
                        cfgm.getEnderchest().set(s, null);
                    }
                }
                cfgm.saveEnderchest();
            }
        }
    }

    public DatabaseManager getDatabaseManager()
    {
        return databaseManager;
    }

    private boolean setupEconomy()
    {
        RegisteredServiceProvider<Economy> economy = getServer().getServicesManager()
                .getRegistration(net.milkbowl.vault.economy.Economy.class);
        if (economy != null)
        {
            eco = economy.getProvider();
        }
        return (eco != null);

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

    public BunkerManager getBunkerManager()
    {
        return bunkerManager;
    }

    public HashMapManager getHashMapManager()
    {
        return hashMapManager;
    }

    public ConfigManager getCfgm()
    {
        return cfgm;
    }

    public static Economy getEco()
    {
        return eco;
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