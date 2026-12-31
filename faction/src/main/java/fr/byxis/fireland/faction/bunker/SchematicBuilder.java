package fr.byxis.fireland.faction.bunker;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;

/**
 * Pastes the schematics of the folder {@code bunker} with WorldEdit. Each file is named after a look and a level, such as
 * {@code tropical3.schem}. A schematic that already stands at its place is not pasted again.
 */
class SchematicBuilder implements BunkerBuilder
{
    private static final String EMPTY = "emptyspace.schem";
    private static final double ENTRANCE_X = -48.5;
    private static final double ENTRANCE_Y = 14;
    private static final double ENTRANCE_Z = -1.5;
    private static final float ENTRANCE_YAW = 180;

    private final Path m_folder;
    private final String m_world;
    private final Plugin m_plugin;
    private final BuildQueue m_queue;
    private final IntFunction<DyeColor> m_colors;

    /**
     * Create the builder.
     *
     * @param _plugin the plugin, whose folder holds the schematics
     * @param _world  the name of the world of the bunkers
     * @param _queue  spreads the works over the ticks
     * @param _colors gives the color of a faction from its number
     */
    SchematicBuilder(Plugin _plugin, String _world, BuildQueue _queue, IntFunction<DyeColor> _colors)
    {
        this.m_plugin = _plugin;
        this.m_folder = _plugin.getDataPath().resolve("bunker");
        this.m_world = _world;
        this.m_queue = _queue;
        this.m_colors = _colors;
    }

    @Override
    public boolean has(String _skin, int _level)
    {
        return Files.isRegularFile(fileOf(_skin, _level));
    }

    @Override
    public void build(Bunker _bunker, Consumer<Optional<Location>> _onBuilt)
    {
        Path file = fileOf(_bunker.skin(), _bunker.level());
        if (!Files.isRegularFile(file))
        {
            Path missing = file;
            file = fileOf(BunkerSkin.DEFAULT, _bunker.level());
            m_plugin.getLogger().log(Level.WARNING, "The schematic {0} is missing, {1} replaces it",
                    new Object[] {missing, file});
        }
        paste(file, _bunker, SiteCleaner::removeDecoration, _onBuilt);
    }

    @Override
    public void erase(Bunker _bunker)
    {
        paste(m_folder.resolve(EMPTY), _bunker, SiteCleaner::removeEverything, corner ->
        {
        });
    }

    private Path fileOf(String _skin, int _level)
    {
        return m_folder.resolve(_skin + _level + ".schem");
    }

    private void paste(Path _file, Bunker _bunker, BiConsumer<World, BoundingBox> _cleaner,
            Consumer<Optional<Location>> _onEnd)
    {
        World world = Bukkit.getWorld(m_world);
        if (world == null)
        {
            m_plugin.getLogger().log(Level.SEVERE, "A bunker cannot be built, the world {0} does not exist", m_world);
            _onEnd.accept(Optional.empty());
            return;
        }
        BunkerPlace place = BunkerPlace.of(_bunker.place());
        Location corner = new Location(world, place.x(), 0, place.z());
        Location entrance = corner.clone().add(ENTRANCE_X, ENTRANCE_Y, ENTRANCE_Z);
        entrance.setYaw(ENTRANCE_YAW);
        m_queue.add(_bunker.place(), new SitePaste(m_plugin, _file, corner,
                m_colors.apply(_bunker.faction()), _cleaner,
                isBuilt -> _onEnd.accept(isBuilt ? Optional.of(entrance) : Optional.empty())));
    }
}
