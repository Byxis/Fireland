package fr.byxis.fireland.survival.infection;

import io.lumine.mythic.bukkit.BukkitAdapter;
import io.lumine.mythic.bukkit.MythicBukkit;
import io.lumine.mythic.core.mobs.ActiveMob;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.entity.Entity;

/**
 * The creatures of MythicMobs. This class needs that plugin.
 */
public class MythicCreatures implements Creatures
{
    private final Logger m_logger;

    /**
     * Create the link.
     *
     * @param _logger receives the names that MythicMobs does not know
     */
    public MythicCreatures(Logger _logger)
    {
        this.m_logger = _logger;
    }

    @Override
    public Optional<String> nameOf(Entity _entity)
    {
        ActiveMob creature = MythicBukkit.inst().getMobManager().getMythicMobInstance(_entity);
        return Optional.ofNullable(creature).map(found -> found.getType().getInternalName());
    }

    @Override
    public void spawn(String _name, Location _place)
    {
        MythicBukkit.inst().getMobManager().getMythicMob(_name).ifPresentOrElse(
                creature -> creature.spawn(BukkitAdapter.adapt(_place), 1),
                () -> m_logger.log(Level.WARNING, "MythicMobs has no creature {0}, see infections.yml", _name));
    }
}
