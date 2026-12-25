package fr.byxis.fireland.hub.building;

import com.sk89q.worldedit.entity.BaseEntity;
import com.sk89q.worldedit.entity.Entity;
import com.sk89q.worldedit.extent.AbstractDelegateExtent;
import com.sk89q.worldedit.extent.Extent;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.util.Location;
import com.sk89q.worldedit.world.biome.BiomeType;
import com.sk89q.worldedit.world.block.BlockStateHolder;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * A world that WorldEdit can read, but not change. The builder is told at the first change that is refused, so a copy of the
 * real map works without any message.
 */
class ClosedExtent extends AbstractDelegateExtent
{
    private final Runnable m_onRefused;
    private boolean m_isTold;

    /**
     * Close a world.
     *
     * @param _world     the world
     * @param _onRefused called once, at the first change
     */
    ClosedExtent(Extent _world, Runnable _onRefused)
    {
        super(_world);
        this.m_onRefused = _onRefused;
    }

    @Override
    public <T extends BlockStateHolder<T>> boolean setBlock(BlockVector3 _place, T _block)
    {
        return refuse();
    }

    @Override
    public boolean setBiome(BlockVector3 _place, BiomeType _biome)
    {
        return refuse();
    }

    @Override
    public @Nullable Entity createEntity(Location _place, BaseEntity _entity)
    {
        refuse();
        return null;
    }

    @Override
    public List<? extends Entity> getEntities()
    {
        return close(super.getEntities());
    }

    @Override
    public List<? extends Entity> getEntities(Region _region)
    {
        return close(super.getEntities(_region));
    }

    private List<? extends Entity> close(List<? extends Entity> _entities)
    {
        return _entities.stream().map(entity -> new ClosedEntity(entity, this::refuse)).toList();
    }

    private boolean refuse()
    {
        if (!m_isTold)
        {
            m_isTold = true;
            m_onRefused.run();
        }
        return false;
    }
}
