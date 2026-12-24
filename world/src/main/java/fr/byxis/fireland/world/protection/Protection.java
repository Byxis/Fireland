package fr.byxis.fireland.world.protection;

import java.util.Set;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

/**
 * What is protected, and where.
 *
 * @param worlds    the names of the protected worlds
 * @param blocks    the blocks that do nothing on a right click
 * @param creatures the creatures that never appear
 */
public record Protection(Set<String> worlds, Set<Material> blocks, Set<EntityType> creatures)
{
    /**
     * Copy the collections.
     */
    public Protection
    {
        worlds = Set.copyOf(worlds);
        blocks = Set.copyOf(blocks);
        creatures = Set.copyOf(creatures);
    }

    /**
     * Tell if the rules exist in a world.
     *
     * @param _world the world
     * @return true if it is protected
     */
    public boolean isActiveIn(World _world)
    {
        return worlds.contains(_world.getName());
    }

    /**
     * Tell if a player must follow the rules. The staff in creative mode does not.
     *
     * @param _player the player
     * @return true in a protected world, except in creative mode
     */
    public boolean appliesTo(Player _player)
    {
        return _player.getGameMode() != GameMode.CREATIVE && isActiveIn(_player.getWorld());
    }
}
