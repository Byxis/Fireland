package fr.byxis.fireland.hub.map.border;

import fr.byxis.fireland.hub.map.Area;
import fr.byxis.fireland.hub.map.MapZone;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Where a builder stands, which decides what they see of the borders. Only the pieces close to them are drawn, because the game
 * does not send what is far away, and to keep the screen clear.
 *
 * @param x      the block from the west to the east
 * @param ground the height of the ground under them
 * @param z      the block from the north to the south
 */
record BorderView(int x, int ground, int z)
{
    /** How far a zone is seen. */
    static final int REACH = 64;

    private static final int WALL_REACH = 48;
    private static final int STEP = 16;
    private static final int NAME_HEIGHT = 5;

    /**
     * List what the builder sees of some zones.
     *
     * @param _zones every zone
     * @return the pieces
     */
    Set<BorderShape> of(Collection<MapZone> _zones)
    {
        Set<BorderShape> shapes = new HashSet<>();
        for (MapZone zone : _zones)
        {
            if (isNear(zone.area()))
            {
                BorderColor color = BorderColor.of(zone.state());
                shapes.addAll(around(zone.area(), color));
                if (!zone.area().contains(x, z))
                {
                    shapes.add(nameOf(zone));
                }
            }
        }
        return shapes;
    }

    /**
     * List what the builder sees of some limits.
     *
     * @param _area  the limits
     * @param _color their color
     * @return the posts and the walls
     */
    List<BorderShape> around(Area _area, BorderColor _color)
    {
        List<BorderShape> shapes = new ArrayList<>();
        int east = _area.maxX() + 1;
        int south = _area.maxZ() + 1;
        int postBottom = Math.floorDiv(ground, STEP) * STEP - STEP;
        for (int cornerZ : new int[] {_area.minZ(), south})
        {
            shapes.add(new BorderShape.Post(_area.minX(), postBottom, cornerZ, _color));
            shapes.add(new BorderShape.Post(east, postBottom, cornerZ, _color));
            int from = Math.max(_area.minX(), center(x) - WALL_REACH);
            int to = Math.min(east, center(x) + WALL_REACH);
            if (from < to && Math.abs(cornerZ - z) <= REACH)
            {
                shapes.add(new BorderShape.Wall(from, ground, cornerZ, to - from, true, _color));
            }
        }
        for (int cornerX : new int[] {_area.minX(), east})
        {
            int from = Math.max(_area.minZ(), center(z) - WALL_REACH);
            int to = Math.min(south, center(z) + WALL_REACH);
            if (from < to && Math.abs(cornerX - x) <= REACH)
            {
                shapes.add(new BorderShape.Wall(cornerX, ground, from, to - from, false, _color));
            }
        }
        return shapes;
    }

    private boolean isNear(Area _area)
    {
        return _area.grow(REACH).contains(x, z);
    }

    private BorderShape nameOf(MapZone _zone)
    {
        Area area = _zone.area();
        return new BorderShape.Name(_zone.name(), _zone.state(), Math.clamp(center(x), area.minX(), area.maxX()),
                ground + NAME_HEIGHT, Math.clamp(center(z), area.minZ(), area.maxZ()));
    }

    private static int center(int _block)
    {
        return Math.floorDiv(_block, STEP) * STEP + STEP / 2;
    }
}
