package fr.byxis.fireland.hub.landmark;

/**
 * A chest that gives the content of a loot table.
 *
 * @param x     the place from the west to the east
 * @param y     the height
 * @param z     the place from the north to the south
 * @param table the name of the table
 */
public record LootLink(int x, int y, int z, String table)
{
    /**
     * Tell if another link is for the same chest.
     *
     * @param _other the other link
     * @return whether the block is the same
     */
    public boolean isSameChest(LootLink _other)
    {
        return x == _other.x && y == _other.y && z == _other.z;
    }
}
