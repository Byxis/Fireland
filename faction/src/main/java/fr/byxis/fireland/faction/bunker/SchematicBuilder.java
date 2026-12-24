package fr.byxis.fireland.faction.bunker;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardReader;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.session.ClipboardHolder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.BoundingBox;

/**
 * Pastes the schematics of the folder {@code bunker} with WorldEdit. Each file is named after a look and a level, such as
 * {@code tropical3.schem}. A schematic that already stands at its place is not pasted again, because it stops the server for a moment.
 */
public class SchematicBuilder implements BunkerBuilder
{
    private static final String EMPTY = "emptyspace.schem";
    private static final double ENTRANCE_X = -48.5;
    private static final double ENTRANCE_Y = 14;
    private static final double ENTRANCE_Z = -1.5;
    private static final float ENTRANCE_YAW = 180;

    private final Path m_folder;
    private final String m_world;
    private final Logger m_logger;

    /**
     * Create the builder.
     *
     * @param _folder the folder of the plugin
     * @param _world  the name of the world of the bunkers
     * @param _logger where the missing files are written
     */
    public SchematicBuilder(Path _folder, String _world, Logger _logger)
    {
        this.m_folder = _folder.resolve("bunker");
        this.m_world = _world;
        this.m_logger = _logger;
    }

    @Override
    public boolean has(String _skin, int _level)
    {
        return Files.isRegularFile(fileOf(_skin, _level));
    }

    @Override
    public Optional<Location> build(Bunker _bunker)
    {
        Path file = fileOf(_bunker.skin(), _bunker.level());
        if (!Files.isRegularFile(file))
        {
            Path missing = file;
            file = fileOf(BunkerSkin.DEFAULT, _bunker.level());
            m_logger.log(Level.WARNING, "The schematic {0} is missing, {1} replaces it", new Object[] {missing, file});
        }
        return paste(file, _bunker, SiteCleaner::removeDecoration).map(SchematicBuilder::entranceOf);
    }

    private static Location entranceOf(Location _corner)
    {
        Location entrance = _corner.clone().add(ENTRANCE_X, ENTRANCE_Y, ENTRANCE_Z);
        entrance.setYaw(ENTRANCE_YAW);
        return entrance;
    }

    @Override
    public void prepare(int _place)
    {
        World world = Bukkit.getWorld(m_world);
        if (world != null)
        {
            SiteGround.load(entranceOf(cornerOf(world, _place)), world::getChunkAtAsync);
        }
    }

    private static Location cornerOf(World _world, int _place)
    {
        BunkerPlace place = BunkerPlace.of(_place);
        return new Location(_world, place.x(), 0, place.z());
    }

    @Override
    public void erase(Bunker _bunker)
    {
        paste(m_folder.resolve(EMPTY), _bunker, SiteCleaner::removeEverything);
    }

    private Path fileOf(String _skin, int _level)
    {
        return m_folder.resolve(_skin + _level + ".schem");
    }

    private Optional<Location> paste(Path _file, Bunker _bunker, BiConsumer<World, BoundingBox> _cleaner)
    {
        World world = Bukkit.getWorld(m_world);
        ClipboardFormat format = ClipboardFormats.findByFile(_file.toFile());
        if (world == null || format == null)
        {
            m_logger.log(Level.SEVERE, "A bunker cannot be built, check the world {0} and the schematic {1}",
                    new Object[] {m_world, _file});
            return Optional.empty();
        }
        Location corner = cornerOf(world, _bunker.place());
        try
        {
            if (!SiteMark.isBuilt(corner, _file))
            {
                SiteMark.remove(corner);
                paste(format, _file, corner, _cleaner);
                SiteMark.write(corner, _file);
            }
            return Optional.of(corner);
        }
        catch (IOException | WorldEditException e)
        {
            m_logger.log(Level.SEVERE, "The schematic " + _file + " cannot be pasted", e);
            return Optional.empty();
        }
    }

    private static void paste(ClipboardFormat _format, Path _file, Location _corner,
            BiConsumer<World, BoundingBox> _cleaner) throws IOException, WorldEditException
    {
        World world = _corner.getWorld();
        try (ClipboardReader reader = _format.getReader(Files.newInputStream(_file));
                EditSession session = WorldEdit.getInstance().newEditSession(BukkitAdapter.adapt(world)))
        {
            Clipboard clipboard = reader.read();
            BlockVector3 corner = BukkitAdapter.asBlockVector(_corner);
            _cleaner.accept(world, siteOf(world, clipboard, corner));
            Operations.complete(new ClipboardHolder(clipboard).createPaste(session).to(corner)
                    .ignoreAirBlocks(false).build());
        }
    }

    private static BoundingBox siteOf(World _world, Clipboard _clipboard, BlockVector3 _corner)
    {
        BlockVector3 first = _clipboard.getMinimumPoint().subtract(_clipboard.getOrigin()).add(_corner);
        return BoundingBox.of(BukkitAdapter.adapt(_world, first),
                BukkitAdapter.adapt(_world, first.add(_clipboard.getDimensions())));
    }
}
