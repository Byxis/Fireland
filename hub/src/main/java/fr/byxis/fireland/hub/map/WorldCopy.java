package fr.byxis.fireland.hub.map;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.entity.BaseEntity;
import com.sk89q.worldedit.extent.Extent;
import com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.function.entity.ExtentEntityCopy;
import com.sk89q.worldedit.function.operation.ForwardExtentCopy;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.function.visitor.EntityVisitor;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.math.transform.Identity;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.util.SideEffect;
import com.sk89q.worldedit.util.SideEffectSet;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BaseBlock;
import fr.byxis.fireland.hub.landmark.Blocks;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Hanging;
import org.bukkit.plugin.Plugin;

/**
 * Copies a part of a world to the memory, and writes it in another world at the same place. Only what is not the same is
 * written, and what belongs to the game stays: the content of the containers, and the entities created by the plugin. Call every
 * method on the main thread.
 */
class WorldCopy
{
    private static final int BIOME = 4;
    /** How many chunks are loaded at the same time. */
    private static final int LANES = 8;
    /** How many ticks the entities of a chunk can take to come from the disk. */
    private static final int PATIENCE = 400;

    private final Plugin m_plugin;
    private final Executor m_pace;
    private final Executor m_nextTick;

    /**
     * Create the copy.
     *
     * @param _plugin the plugin whose entities stay in their world
     * @param _pace   the time that the work takes in each tick
     */
    WorldCopy(Plugin _plugin, Duration _pace)
    {
        this.m_plugin = _plugin;
        this.m_nextTick = ZoneWorker.nextTick(_plugin);
        this.m_pace = new Pace(m_nextTick, _pace, System::nanoTime);
    }

    /**
     * Load the chunk of a place.
     *
     * @param _world the world
     * @param _part  the place, in one chunk
     * @return the chunk, later
     */
    static CompletableFuture<Chunk> load(World _world, Area _part)
    {
        return _world.getChunkAtAsync(Area.chunkOf(_part.minX()), Area.chunkOf(_part.minZ()));
    }

    /**
     * Do something for every part, one after the other in each lane.
     *
     * @param _parts the parts
     * @param _lanes how many parts are handled at the same time
     * @param _step  what to do
     * @param <T>    the type of the parts
     * @return done after the last part
     */
    static <T> CompletableFuture<Void> forEach(List<T> _parts, int _lanes, Function<T, CompletableFuture<Void>> _step)
    {
        CompletableFuture<?>[] lanes = new CompletableFuture<?>[_lanes];
        for (int lane = 0; lane < _lanes; lane++)
        {
            CompletableFuture<Void> steps = CompletableFuture.completedFuture(null);
            for (int index = lane; index < _parts.size(); index += _lanes)
            {
                T part = _parts.get(index);
                steps = steps.thenCompose(done -> _step.apply(part));
            }
            lanes[lane] = steps;
        }
        return CompletableFuture.allOf(lanes);
    }

    /**
     * Read a place, with its biomes and its decoration.
     *
     * @param _world     the world
     * @param _area      the place
     * @param _isEmptied whether the containers look empty
     * @return the content, later
     */
    CompletableFuture<Clipboard> read(World _world, Area _area, boolean _isEmptied)
    {
        CuboidRegion region = Slice.whole(_world, _area).region(_world);
        Clipboard clipboard = new BlockArrayClipboard(region);
        clipboard.setOrigin(region.getMinimumPoint());
        return forEachSlice(_world, _area, (chunk, slice) -> read(chunk, slice, clipboard, _isEmptied)).thenApply(done -> clipboard);
    }

    private CompletableFuture<Void> forEachSlice(World _world, Area _area, BiConsumer<Chunk, Slice> _step)
    {
        return visit(_world, _area, (chunk, part) -> forEach(Slice.cut(_world, part), 1,
                slice -> CompletableFuture.runAsync(() -> _step.accept(chunk, slice), m_pace)));
    }

    /**
     * Do something in every chunk of a place, with its entities.
     *
     * @param _world the world
     * @param _area  the place
     * @param _step  what to do in a chunk, with the part of the place that is inside
     * @return done after the last chunk
     */
    CompletableFuture<Void> forEachChunk(World _world, Area _area, BiConsumer<Chunk, Area> _step)
    {
        return visit(_world, _area, (chunk, part) -> CompletableFuture.runAsync(() -> _step.accept(chunk, part), m_pace));
    }

    private CompletableFuture<Void> visit(World _world, Area _area, BiFunction<Chunk, Area, CompletableFuture<Void>> _visit)
    {
        return forEach(_area.cutByChunk(), LANES, part -> load(_world, part)
                .thenComposeAsync(chunk -> waitForEntities(chunk, PATIENCE), m_nextTick)
                .thenCompose(chunk -> _visit.apply(chunk, part)
                        .whenComplete((done, failure) -> chunk.removePluginChunkTicket(m_plugin))));
    }

    private CompletableFuture<Chunk> waitForEntities(Chunk _chunk, int _ticks)
    {
        _chunk.addPluginChunkTicket(m_plugin);
        if (_chunk.isEntitiesLoaded())
        {
            return CompletableFuture.completedFuture(_chunk);
        }
        if (_ticks == 0)
        {
            _chunk.removePluginChunkTicket(m_plugin);
            return CompletableFuture.failedFuture(new IllegalStateException("The entities of the chunk " + _chunk.getX() + " "
                    + _chunk.getZ() + " of " + _chunk.getWorld().getName() + " do not load"));
        }
        return CompletableFuture.supplyAsync(() -> waitForEntities(_chunk, _ticks - 1), m_nextTick)
                .thenCompose(Function.identity());
    }

    private void read(Chunk _chunk, Slice _slice, Clipboard _clipboard, boolean _isEmptied)
    {
        CuboidRegion region = _slice.region(_chunk.getWorld());
        Extent source = _isEmptied ? new EmptiedExtent(region.getWorld()) : region.getWorld();
        ForwardExtentCopy copy = new ForwardExtentCopy(source, region, _clipboard, region.getMinimumPoint());
        copy.setCopyingBiomes(true);
        copy.setCopyingEntities(false);
        try
        {
            Operations.complete(copy);
        }
        catch (WorldEditException e)
        {
            throw new CompletionException(e);
        }
        for (Entity entity : _chunk.getEntities())
        {
            BaseEntity state = isCopied(entity, _slice) ? BukkitAdapter.adapt(entity).getState() : null;
            if (state != null)
            {
                _clipboard.createEntity(BukkitAdapter.adapt(entity.getLocation()), state);
            }
        }
    }

    private boolean isCopied(Entity _entity, Slice _slice)
    {
        return isDecoration(_entity) && _slice.contains(_entity.getLocation());
    }

    /**
     * Tell if an entity belongs to the decor. What the plugin created, such as a note or the entrance of a nest, stays in its
     * world.
     *
     * @param _entity the entity
     * @return whether it is copied
     */
    boolean isDecoration(Entity _entity)
    {
        boolean isDecor = _entity instanceof Hanging || _entity instanceof ArmorStand || _entity instanceof Display;
        return isDecor && _entity.getPersistentDataContainer().getKeys().stream()
                .noneMatch(key -> key.getNamespace().equals(m_plugin.namespace()));
    }

    /**
     * Write a content where it was read, in any world. What is above and below it does not change.
     *
     * @param _world     the world
     * @param _clipboard the content
     * @param _isKept    tells if a block of this world never changes
     * @return done once everything else is the same
     */
    CompletableFuture<Void> write(World _world, Clipboard _clipboard, Predicate<Block> _isKept)
    {
        int bottom = BukkitAdapter.adapt(_world, _clipboard.getMinimumPoint()).getBlockY();
        int top = BukkitAdapter.adapt(_world, _clipboard.getMaximumPoint()).getBlockY() + 1;
        return forEachSlice(_world, areaOf(_world, _clipboard), (chunk, slice) ->
        {
            if (slice.bottom() < top && slice.top() > bottom)
            {
                write(chunk, slice.between(bottom, top), _clipboard, _isKept);
            }
        });
    }

    /**
     * Get the blocks of a content.
     *
     * @param _clipboard the content
     * @return the blocks, by their place in the world
     */
    static Blocks blocksOf(Clipboard _clipboard)
    {
        return (x, y, z) -> BukkitAdapter.adapt(_clipboard.getBlock(BlockVector3.at(x, y, z)));
    }

    /**
     * Get the place of a content.
     *
     * @param _world     the world where it is
     * @param _clipboard the content
     * @return the place, seen from above
     */
    static Area areaOf(World _world, Clipboard _clipboard)
    {
        Location first = BukkitAdapter.adapt(_world, _clipboard.getMinimumPoint());
        Location last = BukkitAdapter.adapt(_world, _clipboard.getMaximumPoint());
        return new Area(first.getBlockX(), first.getBlockZ(), last.getBlockX(), last.getBlockZ());
    }

    private void write(Chunk _chunk, Slice _slice, Clipboard _clipboard, Predicate<Block> _isKept)
    {
        World world = _chunk.getWorld();
        try (EditSession session = WorldEdit.getInstance().newEditSession(BukkitAdapter.adapt(world)))
        {
            session.setSideEffectApplier(SideEffectSet.none().with(SideEffect.LIGHTING, SideEffect.State.ON));
            for (int y = _slice.bottom(); y < _slice.top(); y++)
            {
                for (int x = _slice.part().minX(); x <= _slice.part().maxX(); x++)
                {
                    for (int z = _slice.part().minZ(); z <= _slice.part().maxZ(); z++)
                    {
                        if (_clipboard.hasBiomes() && _slice.isFirstOfBiome(x, y, z, BIOME))
                        {
                            writeBiome(session, _clipboard, BlockVector3.at(x, y, z));
                        }
                        writeBlock(session, world, _clipboard, BlockVector3.at(x, y, z), _isKept);
                    }
                }
            }
            for (Entity entity : _chunk.getEntities())
            {
                if (isCopied(entity, _slice))
                {
                    entity.remove();
                }
            }
            Operations.complete(new EntityVisitor(_clipboard.getEntities(_slice.region(world)).iterator(),
                    new ExtentEntityCopy(_clipboard.getOrigin().toVector3(), session, _clipboard.getOrigin().toVector3(),
                            new Identity())));
        }
        catch (WorldEditException e)
        {
            throw new CompletionException(e);
        }
    }

    private static void writeBiome(EditSession _session, Clipboard _clipboard, BlockVector3 _place)
    {
        BiomeType biome = _clipboard.getBiome(_place);
        if (biome != null && !biome.equals(_session.getBiome(_place)))
        {
            _session.setBiome(_place, biome);
        }
    }

    private static void writeBlock(EditSession _session, World _world, Clipboard _clipboard, BlockVector3 _place,
                                   Predicate<Block> _isKept) throws WorldEditException
    {
        BaseBlock block = _clipboard.getFullBlock(_place);
        boolean isSame = block.getNbtData() == null
                ? block.toImmutableState().equals(_session.getBlock(_place)) : block.equals(_session.getFullBlock(_place));
        if (isSame)
        {
            return;
        }
        Block current = BukkitAdapter.adapt(_world, _place).getBlock();
        if (!isFilledAgain(current, block) && !_isKept.test(current))
        {
            _session.setBlock(_place, block);
        }
    }

    private static boolean isFilledAgain(Block _current, BaseBlock _block)
    {
        return _current.getType() == BukkitAdapter.adapt(_block.getBlockType()) && _current.getState(false) instanceof Container;
    }
}
