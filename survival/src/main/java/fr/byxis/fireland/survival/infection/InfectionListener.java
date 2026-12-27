package fr.byxis.fireland.survival.infection;

import fr.byxis.fireland.common.event.Deed;
import fr.byxis.fireland.common.event.PlayerDeedEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Spread the infection with the hits, and end it with the death.
 */
public class InfectionListener implements Listener
{
    private static final String DEATH = "death.fireland.infection";
    private static final String DEATH_IN_FRENCH = "%s a succombé à son infection";

    private final Infections m_infections;
    private final InfectionSettings m_settings;
    private final Creatures m_creatures;

    /**
     * Create the listener.
     *
     * @param _infections infects the players
     * @param _settings   the values of the file
     * @param _creatures  the creatures of MythicMobs
     */
    public InfectionListener(Infections _infections, InfectionSettings _settings, Creatures _creatures)
    {
        this.m_infections = _infections;
        this.m_settings = _settings;
        this.m_creatures = _creatures;
    }

    /**
     * Expose a player hit by a creature, or both players of a hit with bare hands.
     *
     * @param _event the hit, which no other listener refused
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent _event)
    {
        if (!(_event.getEntity() instanceof Player victim))
        {
            return;
        }
        if (_event.getDamager() instanceof Player attacker)
        {
            if (_event.getCause() == DamageCause.ENTITY_ATTACK && attacker.getInventory().getItemInMainHand().isEmpty())
            {
                m_infections.touch(attacker, victim);
            }
            return;
        }
        m_creatures.nameOf(_event.getDamager()).flatMap(m_settings::givenBy)
                .ifPresent(kind -> m_infections.expose(victim, kind));
    }

    /**
     * Leave some time to an infected player who comes back.
     *
     * @param _event the connection
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent _event)
    {
        m_infections.comeBack(_event.getPlayer());
    }

    /**
     * Make a creature appear where an infected player dies. The message names the infection only if it is the cause.
     *
     * @param _event the death
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent _event)
    {
        Player player = _event.getEntity();
        m_infections.find(player.getUniqueId()).ifPresent(infection ->
        {
            if (m_infections.isKilling(player))
            {
                _event.deathMessage(Component.translatable(DEATH, DEATH_IN_FRENCH, player.displayName()));
                new PlayerDeedEvent(player, Deed.DIED_OF_INFECTION).callEvent();
            }
            m_infections.forget(player);
            m_creatures.spawn(m_settings.of(infection.kind()).creatureAtDeath(), player.getLocation());
        });
    }
}
