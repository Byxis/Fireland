package fr.byxis.fireland.survival.stealth;

import java.util.Set;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Tameable;

/**
 * Tell which creatures hunt the players. The creatures of MythicMobs count by the vanilla creature that they are made from.
 */
public class Monsters
{
    private final Set<EntityType> m_others;

    /**
     * Create the list.
     *
     * @param _others the monsters that are not hostile in vanilla
     */
    public Monsters(Set<EntityType> _others)
    {
        this.m_others = Set.copyOf(_others);
    }

    /**
     * Tell if an entity is a monster.
     *
     * @param _entity the entity
     * @return false for a player, a peaceful creature or a pet
     */
    public boolean contains(Entity _entity)
    {
        boolean isPet = _entity instanceof Tameable tameable && tameable.isTamed();
        return _entity instanceof Mob && !isPet && (_entity instanceof Enemy || m_others.contains(_entity.getType()));
    }
}
