package fr.byxis.fireland.nest.expedition;

import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.definition.Signals;
import io.papermc.paper.math.BlockPosition;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * The world of the nests, where blocks of redstone start the command blocks of the map.
 */
public class NestWorld
{
    private final World m_world;

    /**
     * Create the access to the world.
     *
     * @param _world the world of the nests
     */
    public NestWorld(World _world)
    {
        this.m_world = _world;
    }

    /**
     * Get the world.
     *
     * @return the world of the nests
     */
    public World get()
    {
        return m_world;
    }

    /**
     * Get where a group arrives.
     *
     * @param _nest the nest
     * @return the middle of the hall
     */
    public Location hallOf(Nest _nest)
    {
        return _nest.hall().toLocation(m_world);
    }

    /**
     * Close the doors and put the rooms back.
     *
     * @param _nest the nest
     */
    public void reset(Nest _nest)
    {
        power(_nest.signals().reset());
    }

    /**
     * Put the rooms back and start the first one, in the order that the map expects.
     *
     * @param _nest       the nest
     * @param _difficulty the chosen difficulty
     */
    public void start(Nest _nest, Difficulty _difficulty)
    {
        Signals signals = _nest.signals();
        reset(_nest);
        if (signals.solo() != null)
        {
            power(signals.solo());
        }
        if (!signals.difficulties().isEmpty())
        {
            power(signals.difficulties().get(_difficulty.ordinal()));
        }
        power(signals.start());
    }

    /**
     * Place a block of redstone. One that is still there from the last time is removed first, because the map would not see
     * any change.
     *
     * @param _at the position
     */
    private void power(BlockPosition _at)
    {
        Block block = _at.toLocation(m_world).getBlock();
        if (block.getType() == Material.REDSTONE_BLOCK)
        {
            block.setType(Material.AIR);
        }
        block.setType(Material.REDSTONE_BLOCK);
    }
}
