package fr.byxis.fireland.hub.map.border;

import fr.byxis.fireland.hub.map.ZoneState;

/**
 * A piece of the borders of a zone that one builder sees.
 */
sealed interface BorderShape
{
    /**
     * Get where it starts, from the west to the east.
     *
     * @return the block
     */
    int x();

    /**
     * Get where it starts, from the north to the south.
     *
     * @return the block
     */
    int z();

    /**
     * A thin and high post in a corner.
     *
     * @param x     the corner from the west to the east
     * @param y     its bottom
     * @param z     the corner from the north to the south
     * @param color its color
     */
    record Post(int x, int y, int z, BorderColor color) implements BorderShape
    {
    }

    /**
     * A low wall that lets the build appear behind.
     *
     * @param x      its west end
     * @param y      its bottom
     * @param z      its north end
     * @param length its length in blocks
     * @param isEast whether it goes to the east. It goes to the south otherwise
     * @param color  its color
     */
    record Wall(int x, int y, int z, int length, boolean isEast, BorderColor color) implements BorderShape
    {
    }

    /**
     * The name of a zone, for somebody outside.
     *
     * @param zone  the name
     * @param state its state
     * @param x     the place from the west to the east
     * @param y     the height
     * @param z     the place from the north to the south
     */
    record Name(String zone, ZoneState state, int x, int y, int z) implements BorderShape
    {
    }
}
