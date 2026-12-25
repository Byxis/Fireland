package fr.byxis.fireland.notebook.listener;

import de.netzkronehd.wgregionevents.events.RegionEnteredEvent;
import fr.byxis.fireland.notebook.Notebooks;
import fr.byxis.fireland.notebook.player.Fact;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Keep the regions of WorldGuard that the players enter. It is created only when WGRegionEvents is there.
 */
public class RegionListener implements Listener
{
    private final Notebooks m_notebooks;

    /**
     * Create the listener.
     *
     * @param _notebooks the notebooks
     */
    public RegionListener(Notebooks _notebooks)
    {
        this.m_notebooks = _notebooks;
    }

    /**
     * Keep a region.
     *
     * @param _event the entrance
     */
    @EventHandler
    public void onEntered(RegionEnteredEvent _event)
    {
        m_notebooks.record(_event.getPlayer(), new Fact(Fact.Kind.REGION, _event.getRegion().getId()));
    }
}
