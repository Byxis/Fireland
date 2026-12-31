package fr.byxis.fireland.faction.bunker;

import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.extent.AbstractDelegateExtent;
import com.sk89q.worldedit.extent.Extent;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.registry.state.Property;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.block.BlockStateHolder;
import com.sk89q.worldedit.world.block.BlockType;
import com.sk89q.worldedit.world.block.BlockTypes;
import java.util.Map;
import java.util.Optional;
import org.bukkit.DyeColor;

/**
 * Paint the blocks that are written through it in the color of a faction, see {@link FactionPaint}. A painted block keeps its
 * direction and the patterns of its banner.
 */
class PaintedExtent extends AbstractDelegateExtent
{
    private final DyeColor m_color;

    /**
     * Create the extent.
     *
     * @param _extent where the blocks are written
     * @param _color  the color of the faction
     */
    PaintedExtent(Extent _extent, DyeColor _color)
    {
        super(_extent);
        this.m_color = _color;
    }

    @Override
    public <B extends BlockStateHolder<B>> boolean setBlock(BlockVector3 _location, B _block) throws WorldEditException
    {
        Optional<BlockType> painted = FactionPaint.repaint(_block.getBlockType().getId(), m_color).map(BlockTypes::get);
        if (painted.isEmpty())
        {
            return super.setBlock(_location, _block);
        }
        BlockState state = painted.get().getDefaultState();
        for (Map.Entry<Property<?>, Object> property : _block.getStates().entrySet())
        {
            state = with(state, painted.get().getProperty(property.getKey().getName()), property.getValue());
        }
        return super.setBlock(_location, state.toBaseBlock(_block.toBaseBlock().getNbtData()));
    }

    @SuppressWarnings("unchecked")
    private static <T> BlockState with(BlockState _state, Property<T> _property, Object _value)
    {
        return _state.with(_property, (T) _value);
    }
}
