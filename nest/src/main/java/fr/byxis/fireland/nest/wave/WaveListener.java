package fr.byxis.fireland.nest.wave;

import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

/**
 * Tells the waves that a monster is gone. A monster that disappears without being killed counts too, so a group is never
 * stuck behind a door.
 */
public class WaveListener implements Listener
{
    private final WaveSpawner m_waves;

    /**
     * Create the listener.
     *
     * @param _waves the running waves
     */
    public WaveListener(WaveSpawner _waves)
    {
        this.m_waves = _waves;
    }

    /**
     * Count a death at once, without waiting for the body to disappear.
     *
     * @param _event the death
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent _event)
    {
        m_waves.forget(_event.getEntity().getUniqueId());
    }

    /**
     * Count any other end, such as a fall into the void or a chunk that is no longer loaded.
     *
     * @param _event the end of the entity
     */
    @EventHandler
    public void onRemove(EntityRemoveFromWorldEvent _event)
    {
        m_waves.forget(_event.getEntity().getUniqueId());
    }
}
