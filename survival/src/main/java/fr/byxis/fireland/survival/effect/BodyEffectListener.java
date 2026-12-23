package fr.byxis.fireland.survival.effect;

import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;

/**
 * Keep the borrowed effects harmless: the infested one spawns silverfish and the oozing one spawns slimes in vanilla.
 */
public class BodyEffectListener implements Listener
{
    /**
     * Stop the creatures that an effect spawns.
     *
     * @param _event the spawn
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent _event)
    {
        EntityType type = _event.getEntityType();
        if (_event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.POTION_EFFECT
                && (type == EntityType.SILVERFISH || type == EntityType.SLIME))
        {
            _event.setCancelled(true);
        }
    }
}
