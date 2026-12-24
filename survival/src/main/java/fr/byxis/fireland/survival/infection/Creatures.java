package fr.byxis.fireland.survival.infection;

import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.entity.Entity;

/**
 * What the infection needs from MythicMobs, which may be missing.
 */
public interface Creatures
{
    /** Without MythicMobs, no creature is known. */
    Creatures NONE = new Creatures()
    {
        @Override
        public Optional<String> nameOf(Entity _entity)
        {
            return Optional.empty();
        }

        @Override
        public void spawn(String _name, Location _place)
        {
        }
    };

    /**
     * Recognize a creature.
     *
     * @param _entity anything in the world
     * @return its name in MythicMobs, or empty if it does not come from there
     */
    Optional<String> nameOf(Entity _entity);

    /**
     * Make a creature appear.
     *
     * @param _name  its name in MythicMobs
     * @param _place where
     */
    void spawn(String _name, Location _place);
}
