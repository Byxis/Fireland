package fr.byxis.fireland.survival.combat;

import me.deecaad.weaponmechanics.weapon.weaponevents.WeaponDamageEntityEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Refuse the hit of a weapon before WeaponMechanics applies it, so a refused shot is not counted in the statistics.
 * This class needs the WeaponMechanics plugin.
 */
public class WeaponFightListener implements Listener
{
    private final FightReferee m_referee;

    /**
     * Create the listener.
     *
     * @param _referee decides if a hit goes on
     */
    public WeaponFightListener(FightReferee _referee)
    {
        this.m_referee = _referee;
    }

    /**
     * Refuse a hit before any other listener reacts to it.
     *
     * @param _event the hit of a weapon
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onWeaponHit(WeaponDamageEntityEvent _event)
    {
        if (m_referee.refuses(_event.getShooter(), _event.getVictim()))
        {
            _event.setCancelled(true);
        }
    }
}
