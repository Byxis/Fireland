package fr.byxis.fireland.analytics.listener;

import fr.byxis.fireland.analytics.fact.PlayerFactType;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Record the first join of each player, and how long they stay connected with the language of their game.
 */
public class SessionListener implements Listener
{
    private static final BigDecimal MILLISECONDS_PER_MINUTE = BigDecimal.valueOf(60_000);

    private final PlayerFacts m_facts;
    private final Clock m_clock;

    /**
     * Create the listener.
     *
     * @param _facts where the facts are recorded
     * @param _clock gives the end of the sessions
     */
    public SessionListener(PlayerFacts _facts, Clock _clock)
    {
        this.m_facts = _facts;
        this.m_clock = _clock;
    }

    /**
     * Record a player who joins for the first time.
     *
     * @param _event the arrival
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent _event)
    {
        Player player = _event.getPlayer();
        if (!player.hasPlayedBefore())
        {
            m_facts.record(PlayerFactType.FIRST_JOIN, player, null);
        }
    }

    /**
     * Record the session of a player who leaves.
     *
     * @param _event the departure
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent _event)
    {
        record(_event.getPlayer());
    }

    /**
     * Record the session of a player at the place where they are now. Call it for the connected players when the server
     * stops, because no departure is announced then.
     *
     * @param _player the player
     */
    public void record(Player _player)
    {
        BigDecimal minutes = BigDecimal.valueOf(m_clock.millis() - _player.getLastLogin())
                .divide(MILLISECONDS_PER_MINUTE, 2, RoundingMode.HALF_UP);
        m_facts.record(PlayerFactType.SESSION, _player, _player.locale().toLanguageTag(), minutes);
    }
}
