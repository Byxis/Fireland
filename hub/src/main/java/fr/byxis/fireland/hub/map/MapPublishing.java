package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.zone.ZoneModule;
import fr.byxis.fireland.hub.building.BuildMode;
import fr.byxis.fireland.hub.building.BuildSettings;
import fr.byxis.fireland.hub.building.MapLock;
import fr.byxis.fireland.hub.landmark.ChunkLandmarks;
import fr.byxis.fireland.hub.landmark.LandmarkNames;
import fr.byxis.fireland.hub.landmark.LootLinks;
import fr.byxis.fireland.hub.landmark.MapLandmarks;
import fr.byxis.fireland.hub.landmark.PhatLootLinks;
import fr.byxis.fireland.hub.moderation.ReturnPlaces;
import fr.byxis.fireland.nest.NestModule;
import fr.byxis.fireland.world.WorldModule;
import fr.byxis.fireland.hub.map.menu.ZoneMenu;
import fr.byxis.fireland.hub.map.menu.ZoneTools;
import java.nio.file.Path;
import java.util.Set;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/**
 * The way of the builds from the world of the builders to the real map. It creates the zones, their review and the updates.
 */
public class MapPublishing
{
    /** How far the blocks of a mast are from its center. */
    private static final int MAST = 3;

    private final Plugin m_plugin;
    private final BuildSettings m_settings;
    private final Messages m_messages;
    private final MapZones m_zones;
    private final ZoneReview m_review;
    private final ZoneEditor m_editor;
    private final MapImport m_import;
    private final MapUpdates m_updates;
    private final MapUpdater m_updater;
    private final RealMap m_map;
    private final LandmarkNames m_names;
    private final LootLinks m_links;
    private final ZoneTools m_tools;

    /**
     * Read the zones and the update to do.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _settings the worlds, and the size of a zone
     * @param _mode     tells who builds
     * @param _world    knows the arrivals, the doors and the notes
     * @param _captures knows the capture zones
     * @param _nests    knows the entrances of the nests
     * @param _messages the texts
     */
    public MapPublishing(Plugin _plugin, BuildSettings _settings, BuildMode _mode, WorldModule _world, ZoneModule _captures,
                         NestModule _nests, Messages _messages)
    {
        this.m_plugin = _plugin;
        this.m_settings = _settings;
        this.m_messages = _messages;
        this.m_links = _plugin.getServer().getPluginManager().isPluginEnabled("PhatLoots")
                ? new PhatLootLinks(_plugin.getLogger()) : LootLinks.NONE;
        LootCopy loot = new LootCopy(m_links);
        MapLandmarks landmarks = new MapLandmarks(_settings.map(), _world, _captures, m_links);
        ChunkLandmarks chunks = new ChunkLandmarks(_nests::nestOf);
        ZoneCheck check = new ZoneCheck(landmarks::all, chunks, _world.doors().readers().keySet());
        Path folder = _plugin.getDataPath().resolve("map");
        ZoneFiles files = new ZoneFiles(folder);
        this.m_zones = new MapZones(files);
        ZoneWork work = new ZoneWorker(_plugin, _settings.world(), _settings.map(), files, check, loot);
        this.m_review = new ZoneReview(_mode, m_zones, files, work, _messages, _plugin.getLogger());
        this.m_editor = new ZoneEditor(_mode, m_zones, m_review::isBusy, ZoneEditor::readSelection, _settings.zoneLimit(),
                _messages);
        this.m_import = new MapImport(folder.resolve("imports"), m_zones, m_editor, m_review, work, _messages);
        this.m_tools = new ZoneTools(_plugin, _mode, m_zones, m_editor, m_review, _messages);
        UpdateFiles updates = new UpdateFiles(folder, files);
        this.m_map = new RealMap(_plugin, _settings.map(), check, loot, area -> mastsAround(landmarks, area));
        this.m_updater = new MapUpdater(updates, m_zones, m_map, _plugin.getLogger());
        this.m_updates = new MapUpdates(updates, m_zones, m_review::isBusy, m_map, m_updater::state, _messages);
        this.m_names = new LandmarkNames(_plugin, _settings.world(), landmarks, chunks, m_links, _messages);
    }

    private static Set<Block> mastsAround(MapLandmarks _landmarks, Area _area)
    {
        Area around = _area.grow(MAST);
        return _landmarks.masts(center -> around.contains(center.x(), center.z()));
    }

    /**
     * Start the listeners, then change the real map if an update waits. The players wait outside meanwhile.
     *
     * @param _mode   tells who builds
     * @param _places finds a free place for a player who is in a new wall
     */
    public void start(BuildMode _mode, ReturnPlaces _places)
    {
        register(new UpdateListener(m_updater, m_messages));
        register(new WallListener(m_plugin, m_settings.map(), m_map, _places));
        register(new ZoneListener(m_review));
        register(m_names);
        m_tools.start();
        Server server = m_plugin.getServer();
        server.getScheduler().runTask(m_plugin, () ->
        {
            m_links.findForgotten();
            World build = server.getWorld(m_settings.world());
            if (build != null)
            {
                m_names.showLoaded(build);
            }
            m_updater.run();
        });
        server.getScheduler().runTaskTimer(m_plugin, new ZoneBar(_mode, m_zones, m_tools.sketches()::hintFor, m_messages)::run,
                ZoneBar.PERIOD_TICKS, ZoneBar.PERIOD_TICKS);
    }

    private void register(Listener _listener)
    {
        m_plugin.getServer().getPluginManager().registerEvents(_listener, m_plugin);
    }

    /**
     * Create the part {@code zone} of the command of the builders.
     *
     * @param _support what the commands share
     * @return the part
     */
    public ZoneCommand zoneCommand(CommandSupport _support)
    {
        return new ZoneCommand(_support, m_zones, m_editor, m_review);
    }

    /**
     * Get the menu of the zones.
     *
     * @return the menu
     */
    public ZoneMenu menu()
    {
        return m_tools.menu();
    }

    /**
     * Create the command of the reviewers.
     *
     * @param _support what the commands share
     * @param _lock    opens and closes the map
     * @return the command
     */
    public MapCommand mapCommand(CommandSupport _support, MapLock _lock)
    {
        return new MapCommand(_support, _lock, m_zones, m_review, m_updates, m_import);
    }
}
