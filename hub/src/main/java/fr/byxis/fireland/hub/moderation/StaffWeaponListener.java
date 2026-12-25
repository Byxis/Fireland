package fr.byxis.fireland.hub.moderation;

import me.deecaad.weaponmechanics.weapon.weaponevents.WeaponPreShootEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Refuses the shots of a moderator during the staff mode. This class needs the WeaponMechanics plugin.
 */
public class StaffWeaponListener implements Listener
{
    private final StaffMode m_mode;

    /**
     * Create the listener.
     *
     * @param _mode who is in the mode
     */
    public StaffWeaponListener(StaffMode _mode)
    {
        this.m_mode = _mode;
    }

    /**
     * Refuse a shot before it uses the ammunition.
     *
     * @param _event the shot
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onShot(WeaponPreShootEvent _event)
    {
        if (m_mode.isInside(_event.getShooter().getUniqueId()))
        {
            _event.setCancelled(true);
        }
    }
}
