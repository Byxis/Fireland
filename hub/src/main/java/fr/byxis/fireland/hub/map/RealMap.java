package fr.byxis.fireland.hub.map;

import com.sk89q.worldedit.extent.clipboard.Clipboard;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * The world of the real map. An update works with long ticks, because nobody plays at this moment.
 */
public class RealMap implements UpdatedMap
{
    private static final Duration TICK = Duration.ofMillis(500);

    private final String m_world;
    private final NamespacedKey m_key;
    private final WorldCopy m_copy;
    private final ZoneCheck m_check;
    private final LootCopy m_loot;
    private final Function<Area, Set<Block>> m_kept;
    private final Executor m_mainThread;
    private final Executor m_background;

    /**
     * Create the access.
     *
     * @param _plugin the plugin that asks for the work
     * @param _world  the name of the world
     * @param _check  finds what an update would break
     * @param _loot   copies the links of the chests
     * @param _kept   gives the blocks of a place that no update changes
     */
    RealMap(Plugin _plugin, String _world, ZoneCheck _check, LootCopy _loot, Function<Area, Set<Block>> _kept)
    {
        this.m_world = _world;
        this.m_key = new NamespacedKey(_plugin, "map-update");
        this.m_mainThread = ZoneWorker.nextTick(_plugin);
        this.m_background = ZoneWorker.background(_plugin);
        this.m_copy = new WorldCopy(_plugin, TICK);
        this.m_check = _check;
        this.m_loot = _loot;
        this.m_kept = _kept;
    }

    private World world()
    {
        return ZoneWorker.findWorld(m_world);
    }

    @Override
    public Optional<PlannedUpdate> last()
    {
        return Optional.ofNullable(world().getPersistentDataContainer().get(m_key, PersistentDataType.STRING))
                .map(PlannedUpdate::of);
    }

    @Override
    public CompletableFuture<Check> check(Path _content)
    {
        World world = world();
        return read(_content).thenCompose(content ->
        {
            Area area = WorldCopy.areaOf(world, content);
            return m_check.find(m_copy, world, area, WorldCopy.blocksOf(content)).thenApply(problems -> new Check(area, problems));
        });
    }

    private CompletableFuture<Clipboard> read(Path _content)
    {
        return CompletableFuture.supplyAsync(() -> Schematics.read(_content), m_background)
                .thenApplyAsync(Function.identity(), m_mainThread);
    }

    @Override
    public CompletableFuture<Void> save(Area _area, Path _file)
    {
        World world = world();
        LootCopy.write(_file, m_loot.in(world, _area));
        return m_copy.read(world, _area, false)
                .thenAcceptAsync(content -> ZoneFiles.replace(_file, file -> Schematics.write(content, file)), m_background)
                .thenApplyAsync(Function.identity(), m_mainThread);
    }

    @Override
    public CompletableFuture<Void> write(Path _content, boolean _isExact)
    {
        World world = world();
        return read(_content).thenCompose(content ->
        {
            Area area = WorldCopy.areaOf(world, content);
            return m_copy.write(world, content, m_kept.apply(area)::contains)
                    .thenRun(() -> m_loot.write(world, area, LootCopy.read(_content), _isExact));
        });
    }

    @Override
    public void finish(Optional<PlannedUpdate> _last)
    {
        World world = world();
        world.save(true);
        PersistentDataContainer data = world.getPersistentDataContainer();
        _last.ifPresentOrElse(update -> data.set(m_key, PersistentDataType.STRING, update.mark()), () -> data.remove(m_key));
        world.save(true);
    }
}
