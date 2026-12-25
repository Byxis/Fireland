package fr.byxis.fireland.servertests;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.generator.ChunkGenerator;

import java.util.List;
import java.util.Random;

/**
 * The worlds that a world manager loads on the real server. Here they are empty, and they are loaded at each start.
 */
public final class EmptyWorlds
{
    private static final List<String> NAMES = List.of("bunker", "essaim", "build");
    private static final int SPAWN_HEIGHT = 64;

    private EmptyWorlds()
    {
    }

    /**
     * Load every world, and create the missing ones.
     */
    static void load()
    {
        NAMES.forEach(name -> new WorldCreator(name).generator(new EmptyGenerator()).createWorld());
    }

    private static final class EmptyGenerator extends ChunkGenerator
    {
        @Override
        public Location getFixedSpawnLocation(World _world, Random _random)
        {
            return new Location(_world, 0, SPAWN_HEIGHT, 0);
        }
    }
}
