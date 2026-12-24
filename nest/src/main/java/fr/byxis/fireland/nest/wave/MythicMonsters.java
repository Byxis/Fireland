package fr.byxis.fireland.nest.wave;

import io.lumine.mythic.bukkit.BukkitAdapter;
import io.lumine.mythic.bukkit.MythicBukkit;
import io.lumine.mythic.core.mobs.ActiveMob;
import io.papermc.paper.math.FinePosition;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;

/**
 * The monsters of MythicMobs. They are never saved with the world, so a crash leaves none behind.
 */
public class MythicMonsters implements Monsters
{
    private static final double LEVEL = 1;

    private final String m_world;

    /**
     * Create the access to the monsters.
     *
     * @param _world the name of the world of the nests
     */
    public MythicMonsters(String _world)
    {
        this.m_world = _world;
    }

    /**
     * Tell if MythicMobs knows a monster.
     *
     * @param _type its name
     * @return whether it can appear
     */
    public static boolean exists(String _type)
    {
        return MythicBukkit.inst().getMobManager().getMythicMob(_type).isPresent();
    }

    @Override
    public Optional<UUID> spawn(String _type, FinePosition _at)
    {
        World world = Bukkit.getWorld(m_world);
        if (world == null)
        {
            return Optional.empty();
        }
        return MythicBukkit.inst().getMobManager().getMythicMob(_type)
                .map(type -> type.spawn(BukkitAdapter.adapt(_at.toLocation(world)), LEVEL))
                .map(monster -> monster.getEntity().getBukkitEntity())
                .filter(Entity::isValid)
                .map(entity ->
                {
                    entity.setPersistent(false);
                    return entity.getUniqueId();
                });
    }

    @Override
    public void remove(UUID _monster)
    {
        MythicBukkit.inst().getMobManager().getActiveMob(_monster).ifPresent(ActiveMob::remove);
    }
}
