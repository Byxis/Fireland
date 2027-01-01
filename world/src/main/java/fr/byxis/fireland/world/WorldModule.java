package fr.byxis.fireland.world;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.task.DatabaseWorker;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.world.ambience.AmbientSoundCommand;
import fr.byxis.fireland.world.ambience.AmbientSoundRepository;
import fr.byxis.fireland.world.ambience.AmbientSounds;
import fr.byxis.fireland.world.ambience.LootSoundListener;
import fr.byxis.fireland.world.ambience.NightAnnouncer;
import fr.byxis.fireland.world.ambience.Seats;
import fr.byxis.fireland.world.ambience.Sky;
import fr.byxis.fireland.world.door.DoorAccess;
import fr.byxis.fireland.world.door.Doors;
import fr.byxis.fireland.world.door.ReaderListener;
import fr.byxis.fireland.world.envoy.EnvoyCommand;
import fr.byxis.fireland.world.envoy.EnvoyListener;
import fr.byxis.fireland.world.envoy.EnvoyPlaces;
import fr.byxis.fireland.world.envoy.EnvoyRepository;
import fr.byxis.fireland.world.envoy.Envoys;
import fr.byxis.fireland.world.heliport.Heliport;
import fr.byxis.fireland.world.heliport.HeliportCommand;
import fr.byxis.fireland.world.heliport.HeliportMenu;
import fr.byxis.fireland.world.note.NoteCommand;
import fr.byxis.fireland.world.note.NoteDialog;
import fr.byxis.fireland.world.note.NoteListener;
import fr.byxis.fireland.world.note.NoteRepository;
import fr.byxis.fireland.world.note.Notes;
import fr.byxis.fireland.world.protection.CobwebTask;
import fr.byxis.fireland.world.protection.ItemFrameListener;
import fr.byxis.fireland.world.protection.NatureListener;
import fr.byxis.fireland.world.protection.PlayerActionListener;
import fr.byxis.fireland.world.respawn.Arrival;
import fr.byxis.fireland.world.respawn.Journey;
import fr.byxis.fireland.world.respawn.JourneyRepository;
import fr.byxis.fireland.world.respawn.RespawnListener;
import fr.byxis.fireland.world.respawn.RespawnPoints;
import fr.byxis.fireland.world.respawn.SafeZoneCommand;
import fr.byxis.fireland.world.safezone.AuctionAccess;
import fr.byxis.fireland.world.safezone.RegionListener;
import fr.byxis.fireland.world.safezone.SafeZoneListener;
import fr.byxis.fireland.world.safezone.SafeZones;
import fr.byxis.fireland.world.safezone.WorldGuardZones;
import fr.byxis.fireland.world.stash.DigListener;
import fr.byxis.fireland.world.stash.Diggings;
import fr.byxis.fireland.world.stash.Marks;
import fr.byxis.fireland.world.stash.StashCommand;
import fr.byxis.fireland.world.stash.StashGround;
import fr.byxis.fireland.world.stash.StashRepository;
import fr.byxis.fireland.world.stash.StashSaveListener;
import fr.byxis.fireland.world.stash.StashSpawner;
import fr.byxis.fireland.world.stash.Stashes;
import java.time.InstantSource;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/**
 * The places of the map. This is the only class that the plugin has to know: it creates the others.
 */
public class WorldModule
{
    private static final long TICKS_PER_SECOND = 20;

    private final Plugin m_plugin;
    private final Server m_server;
    private final Messages m_messages;
    private final CommandSupport m_support;
    private final WorldSettings m_settings;
    private final DatabaseWorker m_worker;
    private final Notes m_notes;
    private final NoteDialog m_noteDialog;
    private final SessionStore<Boolean> m_ambientSounds;
    private final WorldLinks m_links;
    private final SafeZoneSettings m_places;
    private final SafeZones m_safeZones;
    private final SessionStore<Journey> m_journeys;
    private final RespawnPoints m_respawnPoints;
    private final ItemCatalog m_items;
    private final DoorSettings m_doorSettings;
    private final Doors m_doors;
    private final HeliportSettings m_heliportSettings;
    private final HeliportMenu m_heliportMenu;
    private final StashSettings m_stashSettings;
    private final Stashes m_stashes;
    private final Marks m_marks;
    private final EnvoyPlaces m_envoyPlaces;
    private final Envoys m_envoys;

    /**
     * Create the module. Call it before the first player joins.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _database the database, with the tables of {@link WorldSchema}
     * @param _messages the texts
     * @param _players  every known player
     * @param _sessions the data of the connected players
     * @param _wallet   the pocket money of the players
     * @param _items    creates and recognizes the items
     * @param _links    the answers of the other modules
     * @throws IllegalStateException if a file of the module has a mistake
     */
    public WorldModule(Plugin _plugin, Database _database, Messages _messages, PlayerDirectory _players,
                       Sessions _sessions, Wallet _wallet, ItemCatalog _items, WorldLinks _links)
    {
        this.m_plugin = _plugin;
        this.m_server = _plugin.getServer();
        this.m_messages = _messages;
        this.m_support = new CommandSupport(_messages, _players);
        this.m_settings = WorldSettings.load(_plugin.getDataPath(), WorldModule.class.getClassLoader());
        this.m_worker = new DatabaseWorker("world", _plugin.getLogger());
        this.m_notes = new Notes(new NoteRepository(_database), m_worker.background());
        this.m_noteDialog = new NoteDialog(m_notes, _messages);
        this.m_ambientSounds = _sessions.add(new AmbientSoundRepository(_database));
        this.m_links = _links;
        this.m_places = SafeZoneSettings.load(_plugin.getDataPath(), WorldModule.class.getClassLoader());
        this.m_safeZones = new SafeZones(WorldGuardZones::at, m_places.worlds(), m_places.protection(),
                _links.protections(), new AuctionAccess(_plugin), m_server.getPluginManager()::callEvent);
        this.m_journeys = _sessions.add(new JourneyRepository(_database));
        this.m_respawnPoints = new RespawnPoints(m_places, m_journeys, _links.side(),
                RandomGenerator.getDefault()::nextInt);
        this.m_items = _items;
        this.m_doorSettings = DoorSettings.load(_plugin.getDataPath(), WorldModule.class.getClassLoader(), _items::contains);
        this.m_doors = new Doors(_plugin);
        this.m_heliportSettings = HeliportSettings.load(_plugin.getDataPath(), WorldModule.class.getClassLoader());
        this.m_heliportMenu = new HeliportMenu(m_heliportSettings.destinations(),
                new Heliport(m_heliportSettings.seconds(), _wallet, _links, _messages, _plugin.getLogger()), _messages);
        this.m_stashSettings = StashSettings.load(_plugin.getDataPath(), WorldModule.class.getClassLoader(), _items::contains);
        this.m_stashes = new Stashes(new StashRepository(_database), m_worker.background(),
                m_stashSettings.oldAge(), InstantSource.system());
        this.m_marks = new Marks(m_stashes);
        this.m_envoyPlaces = EnvoyPlaces.load(_plugin.getDataPath());
        this.m_envoys = createEnvoys(_database, _links);
    }

    private Envoys createEnvoys(Database _database, WorldLinks _links)
    {
        EnvoySettings settings = EnvoySettings.load(m_plugin.getDataPath(), WorldModule.class.getClassLoader(), m_items::contains);
        return new Envoys(settings, m_envoyPlaces, new Envoys.Dependencies(m_server, m_items, m_messages,
                new EnvoyRepository(_database), m_worker.background(), InstantSource.system(), RandomGenerator.getDefault(),
                _links.level(), command -> m_server.dispatchCommand(m_server.getConsoleSender(), command),
                () -> m_server.getScheduler().runTask(m_plugin, () -> m_server.getWorlds().getFirst().save()),
                m_plugin.getLogger()));
    }

    /**
     * Read the notes and the stashes, then start the listeners and the tasks.
     */
    public void start()
    {
        m_notes.load();
        every(1, m_worker::runAnswers);
        register(new NoteListener(m_notes, m_noteDialog::open, m_messages));
        startAmbience();
        startProtection();
        startSafeZones();
        startStashes();
        startEnvoys();
        register(new ReaderListener(m_plugin, m_doorSettings, new DoorAccess(m_doorSettings, m_items, m_links, m_messages),
                m_doors));
        m_server.getWorlds().stream()
                .flatMap(world -> Arrays.stream(world.getLoadedChunks()))
                .forEach(m_doors::closeForgotten);
        m_server.getScheduler().runTask(m_plugin, this::reportMissingPlaces);
    }

    private void startAmbience()
    {
        Seats seats = new Seats(m_settings.lootSounds().keySet());
        register(seats);
        every(Seats.PERIOD_TICKS, seats::clean);
        register(new LootSoundListener(m_settings.lootSounds()));
        NightAnnouncer night = new NightAnnouncer(m_settings.nightWorlds(), m_messages);
        every(NightAnnouncer.PERIOD_TICKS, () -> night.run(sky(), m_server.getOnlinePlayers()));
        AmbientSounds sounds = new AmbientSounds(m_settings.ambientSounds(), m_ambientSounds,
                RandomGenerator.getDefault()::nextDouble);
        every(m_settings.ambientSounds().periodSeconds() * TICKS_PER_SECOND,
                () -> sounds.run(sky(), m_server.getOnlinePlayers()));
    }

    private void startProtection()
    {
        register(new PlayerActionListener(m_settings.protection()));
        register(new ItemFrameListener(m_settings.protection()));
        register(new NatureListener(m_settings.protection()));
        CobwebTask cobwebs = new CobwebTask(m_settings.protection());
        every(CobwebTask.PERIOD_TICKS, () -> cobwebs.run(m_server.getOnlinePlayers()));
    }

    private void startSafeZones()
    {
        register(new RespawnListener(m_places, m_journeys, m_respawnPoints, m_links.welcomeGift(), m_plugin.getLogger()));
        register(new SafeZoneListener(m_safeZones));
        register(new RegionListener(m_safeZones));
    }

    private void startStashes()
    {
        m_stashes.load();
        Diggings diggings = new Diggings(m_plugin, m_stashSettings, m_stashes, m_marks,
                m_items, m_links.noise(), m_messages);
        register(new DigListener(m_stashes, diggings, m_messages, new ClickPause(m_plugin)));
        register(new StashSaveListener(m_stashes));
        every(Marks.PERIOD_TICKS, m_marks::refresh);
        StashGround ground = new StashGround(m_stashSettings.ground(), place -> WorldGuardZones.at(place).isPresent());
        every(StashSpawner.PERIOD_TICKS, new StashSpawner(m_plugin, m_stashSettings, m_stashes, ground,
                RandomGenerator.getDefault())::run);
    }

    private void startEnvoys()
    {
        m_envoys.load();
        register(new EnvoyListener(m_envoys));
        every(Envoys.PERIOD_TICKS, m_envoys::tick);
        every(Envoys.ANIMATION_PERIOD_TICKS, m_envoys::animate);
    }

    private void register(Listener _listener)
    {
        m_server.getPluginManager().registerEvents(_listener, m_plugin);
    }

    private void every(long _ticks, Runnable _task)
    {
        m_server.getScheduler().runTaskTimer(m_plugin, _task, _ticks, _ticks);
    }

    private void reportMissingPlaces()
    {
        reportMissingWorlds(WorldSettings.FILE, m_settings.worlds());
        reportMissingWorlds(SafeZoneSettings.FILE, m_places.allWorlds());
        reportMissingWorlds(DoorSettings.FILE, m_doorSettings.worlds());
        reportMissingWorlds(HeliportSettings.FILE, m_heliportSettings.worlds());
        reportMissingWorlds(StashSettings.FILE, m_stashSettings.areas().keySet());
        m_places.arrivals().forEach(this::reportArrivalOutside);
    }

    private void reportMissingWorlds(String _file, Set<String> _worlds)
    {
        _worlds.stream()
                .filter(name -> m_server.getWorld(name) == null)
                .forEach(name -> m_plugin.getLogger().warning(
                        _file + ": the world " + name + " is not loaded, so its rules wait for it"));
    }

    private void reportArrivalOutside(String _zone, Arrival _arrival)
    {
        boolean isOutside = _arrival.place().find()
                .filter(location -> !WorldGuardZones.at(location).equals(Optional.of(_zone)))
                .isPresent();
        if (isOutside)
        {
            m_plugin.getLogger().warning(SafeZoneSettings.FILE + ": the arrival of " + _zone + " is not inside this region");
        }
    }

    private Sky sky()
    {
        return Sky.at(m_server.getWorlds().getFirst().getFullTime());
    }

    /**
     * Tell if it is a night of blood moon in the main world. Call it on the main thread.
     *
     * @return true from the nightfall to the sunrise of that night
     */
    public boolean isBloodMoon()
    {
        return sky() == Sky.BLOOD_MOON;
    }

    /**
     * Tell if a player is in a safe zone. Call it on the main thread.
     *
     * @param _player the player
     * @return whether they are inside now
     */
    public boolean isInSafeZone(Player _player)
    {
        return m_safeZones.contains(_player);
    }

    /**
     * Tell if a player can neither hurt another one nor be hurt by them. Call it on the main thread.
     *
     * @param _player the player
     * @return whether they are in a safe zone, or protected for a moment
     */
    public boolean isSheltered(Player _player)
    {
        return m_links.protections().isProtected(_player) || isInSafeZone(_player);
    }

    /**
     * Get the place where a player comes back to when they have no other one. Call it on the main thread.
     *
     * @param _player the player
     * @return their last safe zone, or the base of their nation
     */
    public Location respawnPointOf(Player _player)
    {
        return m_respawnPoints.of(_player);
    }

    /**
     * Get where the players come back to life.
     *
     * @return the settings of the safe zones and of the bases
     */
    public SafeZoneSettings safeZones()
    {
        return m_places;
    }

    /**
     * Get where the helicopter goes.
     *
     * @return the settings of the heliport
     */
    public HeliportSettings heliport()
    {
        return m_heliportSettings;
    }

    /**
     * Get which blocks open the doors.
     *
     * @return the settings of the doors
     */
    public DoorSettings doors()
    {
        return m_doorSettings;
    }

    /**
     * Get the notes of the map, to show again one that has a name. Call it on the main thread.
     *
     * @return the notes
     */
    public Notes notes()
    {
        return m_notes;
    }

    /**
     * Get the commands of the module.
     *
     * @return the commands, to register
     */
    public List<CommandProvider> commands()
    {
        return List.of(new NoteCommand(m_support, m_noteDialog::open), new AmbientSoundCommand(m_support, m_ambientSounds),
                new SafeZoneCommand(m_support, m_respawnPoints), new HeliportCommand(m_support, m_heliportMenu::open),
                new StashCommand(m_support, m_stashes, m_marks),
                new EnvoyCommand(m_support, m_envoyPlaces, m_envoys));
    }

    /**
     * Close the doors, save the stashes, and finish the changes of the notes. Call it when the plugin stops, before the database closes.
     */
    public void stop()
    {
        m_doors.closeAll();
        m_marks.clear();
        m_stashes.save();
        m_envoys.stop();
        m_worker.close();
    }
}
