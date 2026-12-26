package fr.byxis.fireland.hub.map;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Tells the players who connect which zones wait for them.
 */
public class ZoneListener implements Listener
{
    private final ZoneReview m_review;

    /**
     * Create the listener.
     *
     * @param _review knows what waits for whom
     */
    public ZoneListener(ZoneReview _review)
    {
        this.m_review = _review;
    }

    /**
     * Remind a player.
     *
     * @param _event the player who connects
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent _event)
    {
        m_review.join(_event.getPlayer());
    }
}
