package fr.byxis.fireland.hub.map;

import com.sk89q.jnbt.CompoundTag;
import com.sk89q.jnbt.CompoundTagBuilder;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.AbstractDelegateExtent;
import com.sk89q.worldedit.extent.Extent;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.world.block.BaseBlock;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.block.Container;

/**
 * A world whose containers look empty, so an item of the creative mode never arrives in the game with a build. What is only
 * shown stays, such as the books of a shelf.
 */
class EmptiedExtent extends AbstractDelegateExtent
{
    /** What a block hides, whatever it is: the item of a pot or of suspicious sand, a loot of the game, the experience of a furnace. */
    private static final Set<String> HIDDEN = Set.of("item", "LootTable", "LootTableSeed", "RecipesUsed");
    private static final String ITEMS = "Items";

    /**
     * Create the view.
     *
     * @param _world the world
     */
    EmptiedExtent(Extent _world)
    {
        super(_world);
    }

    @Override
    public BaseBlock getFullBlock(BlockVector3 _place)
    {
        BaseBlock block = super.getFullBlock(_place);
        CompoundTag data = block.getNbtData();
        if (data == null)
        {
            return block;
        }
        CompoundTag emptied = empty(data, data.getValue().containsKey(ITEMS) && isContainer(block));
        return emptied.equals(data) ? block : block.toBaseBlock(emptied);
    }

    private static boolean isContainer(BaseBlock _block)
    {
        return BukkitAdapter.adapt(_block.getBlockType()).createBlockData().createBlockState() instanceof Container;
    }

    /**
     * Remove what a player could take out of a block.
     *
     * @param _data        the data of the block
     * @param _isContainer whether its items are not only shown
     * @return the data without them, or the same data if there is nothing to take
     */
    static CompoundTag empty(CompoundTag _data, boolean _isContainer)
    {
        Set<String> removed = new HashSet<>(HIDDEN);
        if (_isContainer)
        {
            removed.add(ITEMS);
        }
        removed.retainAll(_data.getValue().keySet());
        if (removed.isEmpty())
        {
            return _data;
        }
        CompoundTagBuilder builder = _data.createBuilder();
        removed.forEach(builder::remove);
        return builder.build();
    }
}
