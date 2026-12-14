package fr.byxis.fireland.progression.listener;

import de.netzkronehd.wgregionevents.events.RegionEnterEvent;
import fr.byxis.fireland.progression.quest.QuestAction;
import fr.byxis.fireland.progression.quest.Quests;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Count the regions of WorldGuard that the players enter.
 */
public class RegionListener implements Listener
{
    private final Quests m_quests;

    /**
     * Create the listener.
     *
     * @param _quests the quests
     */
    public RegionListener(Quests _quests)
    {
        this.m_quests = _quests;
    }

    /**
     * Count a region.
     *
     * @param _event the entrance
     */
    @EventHandler
    public void onEnter(RegionEnterEvent _event)
    {
        m_quests.record(_event.getPlayer(), new QuestAction.EnterRegion(_event.getRegion().getId()));
    }
}
