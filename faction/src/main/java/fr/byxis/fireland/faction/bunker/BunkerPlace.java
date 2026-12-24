package fr.byxis.fireland.faction.bunker;

/**
 * Where a bunker stands. The places fill a square that grows, and they are far enough for the players not to see each other.
 *
 * @param x the first coordinate
 * @param z the last coordinate
 */
public record BunkerPlace(int x, int z)
{
    private static final int DISTANCE = 500;

    /**
     * Get a place from its number.
     *
     * @param _number the number, from 1
     * @return the place
     */
    public static BunkerPlace of(int _number)
    {
        int side = (int) Math.ceil(Math.sqrt(_number));
        int rest = side * side - _number;
        return rest < side
                ? new BunkerPlace(rest * DISTANCE, (side - 1) * DISTANCE)
                : new BunkerPlace((side - 1) * DISTANCE, (2 * side - rest - 2) * DISTANCE);
    }
}
