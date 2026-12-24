package fr.byxis.fireland.survival.screen;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import java.util.EnumSet;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Show the damage on the screen of who takes it. A damage that was refused shows nothing, so an ally or a player in a safe zone is
 * left alone. The weapons of WeaponMechanics are included, because they announce their damage as the game does.
 */
public class ScreenListener implements Listener
{
    private static final Set<EntityDamageEvent.DamageCause> EXPLOSIONS = EnumSet.of(
            EntityDamageEvent.DamageCause.ENTITY_EXPLOSION, EntityDamageEvent.DamageCause.BLOCK_EXPLOSION);

    private final ScreenEffects m_effects;
    private final ScreenSettings m_settings;

    /**
     * Create the listener.
     *
     * @param _effects  the effects
     * @param _settings the damage that starts them
     */
    public ScreenListener(ScreenEffects _effects, ScreenSettings _settings)
    {
        this.m_effects = _effects;
        this.m_settings = _settings;
    }

    /**
     * Show the wound, and the shock if it comes from an explosion.
     *
     * @param _event the damage
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent _event)
    {
        if (!(_event.getEntity() instanceof Player player))
        {
            return;
        }
        double damage = _event.getFinalDamage();
        if (damage >= m_settings.lightWound())
        {
            m_effects.wound(player, damage >= m_settings.heavyWound());
        }
        if (EXPLOSIONS.contains(_event.getCause()) && damage >= m_settings.lightShock())
        {
            m_effects.shock(player, damage >= m_settings.heavyShock());
        }
    }

    /**
     * Clear the screen of who comes back to life.
     *
     * @param _event the new life
     */
    @EventHandler
    public void onRespawn(PlayerPostRespawnEvent _event)
    {
        m_effects.clear(_event.getPlayer());
    }

    /**
     * Clear the screen in a new world, where the game forgets what it showed.
     *
     * @param _event the travel
     */
    @EventHandler
    public void onChangeWorld(PlayerChangedWorldEvent _event)
    {
        m_effects.clear(_event.getPlayer());
    }

    /**
     * Forget who leaves.
     *
     * @param _event the departure
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent _event)
    {
        m_effects.clear(_event.getPlayer());
    }
}
