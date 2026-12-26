package fr.byxis.fireland.hub.building;

import com.moulberry.axiom.event.AxiomModifyWorldEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Refuses the tools of Axiom on the closed map, also for the operators. This class needs the AxiomPaper plugin.
 */
public class AxiomLock implements Listener
{
    private final MapLock m_lock;

    /**
     * Create the listener.
     *
     * @param _lock tells if the map is closed
     */
    public AxiomLock(MapLock _lock)
    {
        this.m_lock = _lock;
    }

    /**
     * Refuse a change. Axiom also asks when it only reads the world, so the builder reads no message.
     *
     * @param _event the question of Axiom
     */
    @EventHandler(ignoreCancelled = true)
    public void onModify(AxiomModifyWorldEvent _event)
    {
        if (m_lock.isClosed(_event.getWorld()))
        {
            _event.setCancelled(true);
        }
    }
}
