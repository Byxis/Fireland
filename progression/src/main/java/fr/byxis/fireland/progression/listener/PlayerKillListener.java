package fr.byxis.fireland.progression.listener;

import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.progression.level.ExperienceAction;
import fr.byxis.fireland.progression.level.Levels;
import fr.byxis.fireland.progression.nation.Enemy;
import fr.byxis.fireland.progression.nation.Nations;
import fr.byxis.fireland.progression.player.PlayerProgress;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

/**
 * Count the players that a player kills. The same victim counts once a day.
 */
public class PlayerKillListener implements Listener
{
    private final SessionStore<PlayerProgress> m_players;
    private final Levels m_levels;
    private final Nations m_nations;
    private final Clock m_clock;

    /**
     * Create the listener.
     *
     * @param _players the data of the connected players
     * @param _levels  the levels
     * @param _nations the nations
     * @param _clock   the current time
     */
    public PlayerKillListener(SessionStore<PlayerProgress> _players, Levels _levels, Nations _nations, Clock _clock)
    {
        this.m_players = _players;
        this.m_levels = _levels;
        this.m_nations = _nations;
        this.m_clock = _clock;
    }

    /**
     * Reward the player who killed another one.
     *
     * @param _event the death
     */
    @EventHandler(ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent _event)
    {
        Player killer = _event.getEntity().getKiller();
        UUID victim = _event.getEntity().getUniqueId();
        if (killer == null || killer.getUniqueId().equals(victim))
        {
            return;
        }
        LocalDate today = LocalDate.now(m_clock);
        m_players.find(killer.getUniqueId()).filter(progress -> !progress.victims().contains(today, victim))
                .ifPresent(progress ->
                {
                    m_players.update(killer.getUniqueId(),
                            current -> current.withVictims(current.victims().add(today, victim)));
                    m_levels.addExperience(killer, ExperienceAction.PLAYER_KILL);
                    m_nations.countKill(killer, Enemy.PLAYER);
                });
    }
}
