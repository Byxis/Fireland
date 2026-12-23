package fr.byxis.fireland.world;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.task.DatabaseWorker;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.world.ambience.AmbientSoundCommand;
import fr.byxis.fireland.world.ambience.AmbientSoundRepository;
import fr.byxis.fireland.world.ambience.AmbientSounds;
import fr.byxis.fireland.world.ambience.LootSoundListener;
import fr.byxis.fireland.world.ambience.NightAnnouncer;
import fr.byxis.fireland.world.ambience.Seats;
import fr.byxis.fireland.world.ambience.Sky;
import fr.byxis.fireland.world.note.NoteCommand;
import fr.byxis.fireland.world.note.NoteDialog;
import fr.byxis.fireland.world.note.NoteListener;
import fr.byxis.fireland.world.note.NoteRepository;
import fr.byxis.fireland.world.note.Notes;
import fr.byxis.fireland.world.protection.CobwebTask;
import fr.byxis.fireland.world.protection.ItemFrameListener;
import fr.byxis.fireland.world.protection.NatureListener;
import fr.byxis.fireland.world.protection.PlayerActionListener;
import java.util.List;
import java.util.random.RandomGenerator;
import org.bukkit.Server;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/**
 * The places of the map. This is the only class that the plugin has to know: it creates the others. For now it holds the
 * notes, the ambience and the protected blocks. The other parts of the RFC follow, one at a time.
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

    /**
     * Create the module. Call it before the first player joins.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _database the database, with the tables of {@link WorldSchema}
     * @param _messages the texts
     * @param _players  every known player
     * @param _sessions the data of the connected players
     * @throws IllegalStateException if {@code world.yml} has a mistake
     */
    public WorldModule(Plugin _plugin, Database _database, Messages _messages, PlayerDirectory _players,
                       Sessions _sessions)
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
    }

    /**
     * Read the notes, then start the listeners and the tasks.
     */
    public void start()
    {
        m_notes.load();
        every(1, m_worker::runAnswers);
        register(new NoteListener(m_notes, m_noteDialog::open, m_messages));
        startAmbience();
        startProtection();
        m_server.getScheduler().runTask(m_plugin, this::reportMissingWorlds);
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

    private void register(Listener _listener)
    {
        m_server.getPluginManager().registerEvents(_listener, m_plugin);
    }

    private void every(long _ticks, Runnable _task)
    {
        m_server.getScheduler().runTaskTimer(m_plugin, _task, _ticks, _ticks);
    }

    private void reportMissingWorlds()
    {
        m_settings.worlds().stream()
                .filter(name -> m_server.getWorld(name) == null)
                .forEach(name -> m_plugin.getLogger().warning(
                        WorldSettings.FILE + ": the world " + name + " is not loaded, so its rules wait for it"));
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
     * Get the commands of the module.
     *
     * @return the commands, to register
     */
    public List<CommandProvider> commands()
    {
        return List.of(new NoteCommand(m_support, m_noteDialog::open), new AmbientSoundCommand(m_support, m_ambientSounds));
    }

    /**
     * Finish the changes of the notes. Call it when the plugin stops, before the database closes.
     */
    public void stop()
    {
        m_worker.close();
    }
}
