package fr.byxis.fireland.analytics.listener;

import fr.byxis.fireland.analytics.fact.PlayerFactType;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

/**
 * Record the death of each player with its cause, and the kill of the player behind it.
 */
public class DeathListener implements Listener
{
    private static final String PLAYER = "player";

    private final PlayerFacts m_facts;

    /**
     * Create the listener.
     *
     * @param _facts where the facts are recorded
     */
    public DeathListener(PlayerFacts _facts)
    {
        this.m_facts = _facts;
    }

    /**
     * Record a death at the place of the victim and, if another player killed them, a kill at the place of the killer.
     *
     * @param _event the death
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent _event)
    {
        Player victim = _event.getPlayer();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim))
        {
            m_facts.record(PlayerFactType.DEATH, victim, nameCause(_event.getDamageSource(), victim));
            return;
        }
        m_facts.record(PlayerFactType.DEATH, victim, PLAYER);
        m_facts.record(PlayerFactType.KILL, killer, null);
    }

    private static String nameCause(DamageSource _source, Player _victim)
    {
        Entity attacker = _source.getCausingEntity();
        if (attacker == null || attacker.equals(_victim))
        {
            return _source.getDamageType().getKey().getKey();
        }
        return attacker.getType().getKey().getKey();
    }
}
