package fr.byxis.fireland.survival.injury;

import fr.byxis.fireland.common.event.Deed;
import fr.byxis.fireland.common.event.PlayerDeedEvent;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.PlayerDeathEvent;

/**
 * Make the falls more dangerous, except in a nest, and heal the players who die.
 */
public class FallListener implements Listener
{
    private final Injuries m_injuries;
    private final InjuryRules m_rules;
    private final Predicate<Player> m_isInNest;

    /**
     * Create the listener.
     *
     * @param _injuries breaks and heals the legs
     * @param _rules    the rules of the falls
     * @param _isInNest tells if a player is in a nest, where a fall stays the one of the game
     */
    public FallListener(Injuries _injuries, InjuryRules _rules, Predicate<Player> _isInNest)
    {
        this.m_injuries = _injuries;
        this.m_rules = _rules;
        this.m_isInNest = _isInNest;
    }

    /**
     * Change the damage of a fall.
     *
     * @param _event the damage
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFall(EntityDamageEvent _event)
    {
        if (isDangerousFall(_event))
        {
            _event.setDamage(m_rules.damageOf(_event.getDamage(), isSoft(_event.getEntity().getLocation().getBlock())));
        }
    }

    /**
     * Break the leg of a player who survives a fall, once its damage is final, and tell if the landing was soft.
     *
     * @param _event the damage
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLanding(EntityDamageEvent _event)
    {
        if (!isDangerousFall(_event) || !(_event.getEntity() instanceof Player player))
        {
            return;
        }
        if (isSoft(player.getLocation().getBlock()))
        {
            new PlayerDeedEvent(player, Deed.SOFTENED_FALL).callEvent();
        }
        if (_event.getFinalDamage() < player.getHealth() && m_rules.isLegBroken(_event.getDamage()))
        {
            m_injuries.breakLeg(player);
        }
    }

    /**
     * Heal a player who dies.
     *
     * @param _event the death
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent _event)
    {
        m_injuries.heal(_event.getPlayer());
    }

    private boolean isDangerousFall(EntityDamageEvent _event)
    {
        return _event.getCause() == DamageCause.FALL && _event.getEntity() instanceof Player player
                && !m_isInNest.test(player);
    }

    /**
     * Tell if a landing is soft. The leaves are under the feet, but a player on farmland stands lower than a full block, so
     * the wheat is above the block of their feet.
     *
     * @param _feet the block at the feet of the player
     * @return whether there are leaves or wheat
     */
    private static boolean isSoft(Block _feet)
    {
        return Tag.LEAVES.isTagged(_feet.getRelative(0, -1, 0).getType())
                || _feet.getType() == Material.WHEAT
                || _feet.getRelative(0, 1, 0).getType() == Material.WHEAT;
    }
}
