package fr.byxis.fireland.survival.thirst;

import fr.byxis.fireland.survival.effect.Mortals;
import java.util.Collection;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

/**
 * Take the speed of the sprint away from the thirsty players, who then run at the speed of a walk. Their hunger bar keeps
 * showing their real hunger. Run it on the main thread at every tick, to follow the start and the end of each sprint.
 */
public class SprintBlock
{
    private static final double SPRINT_BONUS = 0.3;
    private static final double SLOWDOWN = -SPRINT_BONUS / (1 + SPRINT_BONUS);

    private final Predicate<UUID> m_isThirsty;
    private final NamespacedKey m_key;

    /**
     * Create the block.
     *
     * @param _isThirsty tells if a player is thirsty
     * @param _key       the name of the slowdown on the speed of a player
     */
    public SprintBlock(Predicate<UUID> _isThirsty, NamespacedKey _key)
    {
        this.m_isThirsty = _isThirsty;
        this.m_key = _key;
    }

    /**
     * Run once for every connected player.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        _players.forEach(this::update);
    }

    private void update(Player _player)
    {
        AttributeInstance speed = _player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (!isBlocked(_player))
        {
            speed.removeModifier(m_key);
        }
        else if (speed.getModifier(m_key) == null)
        {
            speed.addTransientModifier(new AttributeModifier(m_key, SLOWDOWN, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
    }

    private boolean isBlocked(Player _player)
    {
        return _player.isSprinting() && Mortals.isMortal(_player) && m_isThirsty.test(_player.getUniqueId());
    }
}
