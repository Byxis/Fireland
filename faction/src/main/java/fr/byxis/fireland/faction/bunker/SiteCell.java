package fr.byxis.fireland.faction.bunker;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * A small part of a schematic, short to paste.
 *
 * @param x      the first column, from the corner of the schematic
 * @param y      the lowest layer
 * @param z      the first row
 * @param width  how many columns
 * @param height how many layers
 * @param length how many rows
 */
record SiteCell(int x, int y, int z, int width, int height, int length)
{
    private static final int SIZE = 8;

    /**
     * Cut a schematic. Each block is in exactly one cell.
     *
     * @param _width  its columns
     * @param _height its layers
     * @param _length its rows
     * @return the cells
     */
    static Deque<SiteCell> cut(int _width, int _height, int _length)
    {
        Deque<SiteCell> cells = new ArrayDeque<>();
        for (int x = 0; x < _width; x += SIZE)
        {
            for (int z = 0; z < _length; z += SIZE)
            {
                for (int y = 0; y < _height; y += SIZE)
                {
                    cells.add(new SiteCell(x, y, z, Math.min(SIZE, _width - x), Math.min(SIZE, _height - y),
                            Math.min(SIZE, _length - z)));
                }
            }
        }
        return cells;
    }
}
