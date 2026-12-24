package fr.byxis.fireland.survival.combat;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.survival.SurvivalMessage;
import java.util.Optional;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Apply the rules of the fights between players: refuse the damage, start and end the combats, and kill who flees. The
 * weapons of WeaponMechanics announce their damage as any other, so this class does not know them.
 */
public class FightListener implements Listener
{
    private static final int BLOOD_DROPS = 20;
    private static final double BLOOD_SPEED = 0.1;

    private final Combats m_combats;
    private final FightReferee m_referee;
    private final CombatBars m_bars;
    private final Messages m_messages;
    private final EventPublisher m_events;

    /**
     * Create the listener.
     *
     * @param _combats  who is in combat
     * @param _referee  decides if a hit goes on
     * @param _bars     shows the time left
     * @param _messages the texts
     * @param _events   announces the combats that start
     */
    public FightListener(Combats _combats, FightReferee _referee, CombatBars _bars, Messages _messages,
                         EventPublisher _events)
    {
        this.m_combats = _combats;
        this.m_referee = _referee;
        this.m_bars = _bars;
        this.m_messages = _messages;
        this.m_events = _events;
    }

    /**
     * Refuse a fight before any other listener reacts to the damage.
     *
     * @param _event the damage
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onFight(EntityDamageEvent _event)
    {
        if (m_referee.refuses(_event.getDamageSource().getCausingEntity(), _event.getEntity()))
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Put both players in combat, once nobody refused the damage.
     *
     * @param _event the damage
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageEvent _event)
    {
        if (_event.getEntity() instanceof Player victim)
        {
            attackerOf(_event, victim).ifPresent(attacker ->
            {
                if (canFight(attacker))
                {
                    announce(attacker, m_combats.enter(attacker.getUniqueId()));
                }
                if (canFight(victim))
                {
                    announce(victim, m_combats.enter(victim.getUniqueId(), attacker.getUniqueId()));
                }
            });
        }
    }

    /**
     * Show the blood of a player who is hurt by anyone.
     *
     * @param _event the damage
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWound(EntityDamageByEntityEvent _event)
    {
        if (_event.getEntity() instanceof Player victim)
        {
            Location chest = victim.getLocation().add(0, 1, 0);
            victim.getWorld().spawnParticle(Particle.ITEM, chest, BLOOD_DROPS, 0, 0, 0, BLOOD_SPEED,
                    new ItemStack(Material.REDSTONE_BLOCK));
        }
    }

    private static Optional<Player> attackerOf(EntityDamageEvent _event, Player _victim)
    {
        return _event.getDamageSource().getCausingEntity() instanceof Player attacker && !attacker.equals(_victim)
                ? Optional.of(attacker) : Optional.empty();
    }

    private static boolean canFight(Player _player)
    {
        return !_player.getGameMode().isInvulnerable();
    }

    private void announce(Player _player, boolean _isNew)
    {
        m_bars.show(_player, m_combats.remaining(_player.getUniqueId()));
        if (_isNew)
        {
            m_messages.error(_player, SurvivalMessage.COMBAT_STARTED, Placeholders.number("seconds",
                    Combats.secondsToShow(m_combats.remaining(_player.getUniqueId()))));
            m_events.publish(new CombatStartedEvent(_player));
        }
    }

    /**
     * End the combat of a player who dies.
     *
     * @param _event the death
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent _event)
    {
        m_combats.leave(_event.getEntity().getUniqueId());
        m_bars.hide(_event.getEntity());
    }

    /**
     * Kill a player who leaves during a combat, for the profit of the last one who hit them.
     * A player who is kicked stays alive, but the combat waits for them.
     *
     * @param _event the player who leaves, before their data is saved
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent _event)
    {
        Player player = _event.getPlayer();
        m_referee.forget(player);
        m_bars.hide(player);
        if (_event.getReason() != PlayerQuitEvent.QuitReason.KICKED && m_combats.isFighting(player.getUniqueId()))
        {
            m_combats.attackerOf(player.getUniqueId()).map(player.getServer()::getPlayer).ifPresent(player::setKiller);
            player.setHealth(0);
            m_messages.error(Audience.audience(player.getServer().getOnlinePlayers()), SurvivalMessage.COMBAT_FLED,
                    Placeholder.unparsed("player", player.getName()));
        }
    }
}
