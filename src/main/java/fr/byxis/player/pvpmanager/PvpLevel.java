package fr.byxis.player.pvpmanager;

import fr.byxis.fireland.Fireland;
import fr.byxis.fireland.progression.level.Levels;
import fr.byxis.fireland.utilities.InGameUtilities;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/**
 * Forbid the fights between players below a level, or if one of them is in a safe zone or protected.
 */
public class PvpLevel implements Listener
{
    private static final int MINIMUM = 10;

    /**
     * Cancel the damage if one of the two players cannot fight.
     *
     * @param _event the damage
     */
    @EventHandler
    public void onDamage(EntityDamageByEntityEvent _event)
    {
        if (!(_event.getDamager() instanceof Player damager) || !(_event.getEntity() instanceof Player target))
        {
            return;
        }
        if (Fireland.getWorld().isSheltered(damager) || Fireland.getWorld().isSheltered(target))
        {
            _event.setCancelled(true);
            return;
        }
        Levels levels = Fireland.getProgression().levels();
        if (levels.levelOf(target) < MINIMUM)
        {
            InGameUtilities.sendPlayerError(damager, "Ce joueur n'a pas accès au pvp, son niveau est inférieur à 10.");
            _event.setCancelled(true);
        }
        else if (levels.levelOf(damager) < MINIMUM)
        {
            InGameUtilities.sendPlayerError(damager, "vous n'avez pas accès au pvp, votre niveau est inférieur à 10.");
            _event.setCancelled(true);
        }
    }
}
