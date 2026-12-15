package fr.byxis.fireland.analytics.listener;

import fr.byxis.fireland.analytics.fact.FactPosition;
import fr.byxis.fireland.analytics.fact.FactTotals;
import fr.byxis.fireland.analytics.fact.ItemNames;
import fr.byxis.fireland.analytics.fact.PlayerFactType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;
import me.deecaad.weaponmechanics.weapon.damage.DamagePoint;
import me.deecaad.weaponmechanics.weapon.weaponevents.WeaponDamageEntityEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Add up the hits, the headshots and the damage of each weapon, for players and creatures alike. This class needs the
 * WeaponMechanics plugin.
 */
public class CombatListener implements Listener
{
    private final FactTotals m_totals;
    private final ItemNames m_items;

    /**
     * Create the listener.
     *
     * @param _totals adds up the hits until they are recorded
     * @param _items  names the weapons
     */
    public CombatListener(FactTotals _totals, ItemNames _items)
    {
        this.m_totals = _totals;
        this.m_items = _items;
    }

    /**
     * Count a hit by a player.
     *
     * @param _event the damage of a weapon
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWeaponDamage(WeaponDamageEntityEvent _event)
    {
        if (_event.getShooter() instanceof Player shooter)
        {
            String weapon = _event.getWeaponStack() == null ? _event.getWeaponTitle() : m_items.name(_event.getWeaponStack());
            hit(shooter, weapon, _event.getFinalDamage(), _event.getPoint() == DamagePoint.HEAD);
        }
    }

    /**
     * Count a hit.
     *
     * @param _shooter  who hit
     * @param _weapon   the name of the weapon
     * @param _damage   the damage done
     * @param _isHead   whether the hit was in the head
     */
    public void hit(Player _shooter, String _weapon, double _damage, boolean _isHead)
    {
        UUID player = _shooter.getUniqueId();
        FactPosition position = FactPosition.of(_shooter.getLocation());
        m_totals.add(PlayerFactType.WEAPON_HIT, player, _weapon, BigDecimal.ONE, position);
        if (_isHead)
        {
            m_totals.add(PlayerFactType.WEAPON_HEADSHOT, player, _weapon, BigDecimal.ONE, position);
        }
        m_totals.add(PlayerFactType.WEAPON_DAMAGE, player, _weapon,
                BigDecimal.valueOf(_damage).setScale(2, RoundingMode.HALF_UP), position);
    }
}
