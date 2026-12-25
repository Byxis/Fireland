package fr.byxis.fireland.hub.building;

import com.sk89q.worldedit.entity.BaseEntity;
import com.sk89q.worldedit.entity.Entity;
import com.sk89q.worldedit.extent.Extent;
import com.sk89q.worldedit.util.Location;
import java.util.function.BooleanSupplier;
import org.jetbrains.annotations.Nullable;

/**
 * An entity that WorldEdit can read, but neither move nor remove.
 */
class ClosedEntity implements Entity
{
    private final Entity m_entity;
    private final BooleanSupplier m_refuse;

    /**
     * Close an entity.
     *
     * @param _entity the entity
     * @param _refuse called at each change, and answers that nothing changed
     */
    ClosedEntity(Entity _entity, BooleanSupplier _refuse)
    {
        this.m_entity = _entity;
        this.m_refuse = _refuse;
    }

    @Override
    public @Nullable BaseEntity getState()
    {
        return m_entity.getState();
    }

    @Override
    public boolean remove()
    {
        return m_refuse.getAsBoolean();
    }

    @Override
    public Location getLocation()
    {
        return m_entity.getLocation();
    }

    @Override
    public boolean setLocation(Location _location)
    {
        return m_refuse.getAsBoolean();
    }

    @Override
    public Extent getExtent()
    {
        return m_entity.getExtent();
    }

    @Override
    public <T> @Nullable T getFacet(Class<? extends T> _facet)
    {
        return m_entity.getFacet(_facet);
    }
}
