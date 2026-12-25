package fr.byxis.fireland.world.stash;

import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Save the stashes at the same moment as the inventories of the players and the items on the ground.
 */
public class StashSaveListener implements Listener
{
    private final Stashes m_stashes;

    /**
     * Create the listener.
     *
     * @param _stashes the stashes
     */
    public StashSaveListener(Stashes _stashes)
    {
        this.m_stashes = _stashes;
    }

    /**
     * Save every stash.
     *
     * @param _event the save of the players
     */
    @EventHandler
    public void onSave(PlayerDataSaveEvent _event)
    {
        m_stashes.save();
    }
}
