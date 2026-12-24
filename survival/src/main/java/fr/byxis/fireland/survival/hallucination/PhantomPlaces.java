package fr.byxis.fireland.survival.hallucination;

import java.util.Optional;
import java.util.function.DoubleSupplier;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Find where a player can believe to see a creature: on the ground, in sight, far enough, and on a side of the screen.
 */
public class PhantomPlaces
{
    private static final int TRIES = 12;
    private static final double NEAREST_DISTANCE = 10;
    private static final double DISTANCE_RANGE = 8;
    private static final double SMALLEST_ANGLE = 15;
    private static final double ANGLE_RANGE = 30;
    private static final int HEIGHT_RANGE = 3;
    private static final double EYES = 1.6;
    private static final double MIDDLE = 0.5;

    private final Illusions m_illusions;
    private final DoubleSupplier m_dice;

    /**
     * Create the search.
     *
     * @param _illusions tells what a player can see
     * @param _dice      gives a number from 0 included to 1 excluded
     */
    public PhantomPlaces(Illusions _illusions, DoubleSupplier _dice)
    {
        this.m_illusions = _illusions;
        this.m_dice = _dice;
    }

    /**
     * Find a place.
     *
     * @param _player who will see the creature
     * @return the place, turned towards the player, or empty when there is none, for example in a small room
     */
    public Optional<Location> find(Player _player)
    {
        for (int i = 0; i < TRIES; i++)
        {
            Optional<Location> place = findGround(chooseDirection(_player))
                    .filter(found -> m_illusions.isInSight(_player, found.clone().add(0, EYES, 0)));
            if (place.isPresent())
            {
                return place.map(found -> found.setDirection(
                        _player.getLocation().subtract(found).toVector()));
            }
        }
        return Optional.empty();
    }

    private Location chooseDirection(Player _player)
    {
        double side = m_dice.getAsDouble() < 1.0 / 2 ? -1 : 1;
        double angle = side * (SMALLEST_ANGLE + ANGLE_RANGE * m_dice.getAsDouble());
        double distance = NEAREST_DISTANCE + DISTANCE_RANGE * m_dice.getAsDouble();
        Location place = _player.getLocation();
        place.setPitch(0);
        place.setYaw((float) (place.getYaw() + angle));
        return place.add(place.getDirection().multiply(distance));
    }

    private static Optional<Location> findGround(Location _near)
    {
        World world = _near.getWorld();
        int x = _near.getBlockX();
        int z = _near.getBlockZ();
        if (!world.isChunkLoaded(x >> 4, z >> 4))
        {
            return Optional.empty();
        }
        for (int y = _near.getBlockY() + HEIGHT_RANGE; y >= _near.getBlockY() - HEIGHT_RANGE; y--)
        {
            if (world.getBlockAt(x, y - 1, z).getType().isOccluding() && isFree(world.getBlockAt(x, y, z).getType())
                    && isFree(world.getBlockAt(x, y + 1, z).getType()))
            {
                return Optional.of(new Location(world, x + MIDDLE, y, z + MIDDLE));
            }
        }
        return Optional.empty();
    }

    private static boolean isFree(Material _block)
    {
        return !_block.isCollidable() && _block != Material.WATER && _block != Material.LAVA;
    }
}
