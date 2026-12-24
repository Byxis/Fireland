package fr.byxis.fireland.hub.moderation;

import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * A flat ground with a wall on it, because MockBukkit does not know the shape of the blocks. This class contains no test.
 */
class FlatTerrain implements Terrain
{
    private Optional<Double> m_ground = Optional.empty();
    private double m_wall = Double.NEGATIVE_INFINITY;

    /**
     * Put the ground under every player.
     *
     * @param _height its height
     */
    void setGround(double _height)
    {
        this.m_ground = Optional.of(_height);
    }

    /**
     * Remove the ground, as above the void or above lava.
     */
    void removeGround()
    {
        this.m_ground = Optional.empty();
    }

    /**
     * Fill every place below a height with blocks.
     *
     * @param _top the first free height
     */
    void build(double _top)
    {
        this.m_wall = _top;
    }

    @Override
    public Optional<Location> findGround(Location _from)
    {
        return m_ground.map(height ->
        {
            Location ground = _from.clone();
            ground.setY(height);
            return ground;
        });
    }

    @Override
    public boolean isBlocked(Player _player, Location _place)
    {
        return _place.getY() < m_wall;
    }
}
