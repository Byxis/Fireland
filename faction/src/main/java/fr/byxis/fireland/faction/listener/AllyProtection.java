package fr.byxis.fireland.faction.listener;

import fr.byxis.fireland.faction.Factions;
import me.deecaad.weaponmechanics.weapon.weaponevents.WeaponDamageEntityEvent;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Stops the hits between two allies, whether they come from a hand, a projectile, an explosion or a weapon.
 */
public class AllyProtection implements Listener
{
    private final Factions m_factions;

    /**
     * Create the listener.
     *
     * @param _factions the factions
     */
    public AllyProtection(Factions _factions)
    {
        this.m_factions = _factions;
    }

    /**
     * Stop the hit of an ally.
     *
     * @param _event the hit
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent _event)
    {
        if (areAllies(_event.getEntity(), _event.getDamageSource().getCausingEntity()))
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Stop the shot of an ally.
     *
     * @param _event the shot
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onShot(WeaponDamageEntityEvent _event)
    {
        if (areAllies(_event.getVictim(), _event.getShooter()))
        {
            _event.setCancelled(true);
        }
    }

    private boolean areAllies(Entity _victim, @Nullable Entity _attacker)
    {
        return _victim instanceof Player && _attacker instanceof Player
                && m_factions.areAllies(_victim.getUniqueId(), _attacker.getUniqueId());
    }
}
