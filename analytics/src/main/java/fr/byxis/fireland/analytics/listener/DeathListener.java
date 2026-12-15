package fr.byxis.fireland.analytics.listener;

import fr.byxis.fireland.analytics.fact.ItemNames;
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
 * Record the death of each player with its cause, and the kill of the player behind it with their weapon.
 */
public class DeathListener implements Listener
{
    private static final String PLAYER = "player";

    private final PlayerFacts m_facts;
    private final ItemNames m_items;

    /**
     * Create the listener.
     *
     * @param _facts where the facts are recorded
     * @param _items names the weapon of a kill
     */
    public DeathListener(PlayerFacts _facts, ItemNames _items)
    {
        this.m_facts = _facts;
        this.m_items = _items;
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
        m_facts.record(PlayerFactType.KILL, killer, m_items.name(killer.getInventory().getItemInMainHand()));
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
