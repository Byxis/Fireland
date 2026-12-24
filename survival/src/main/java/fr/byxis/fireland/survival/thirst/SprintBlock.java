package fr.byxis.fireland.survival.thirst;

import fr.byxis.fireland.survival.effect.Mortals;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

/**
 * Stop the thirsty players from sprinting, as hunger does. The game of the player refuses to sprint with a food level of 6
 * or less, so the server shows them such a level and keeps their real hunger. Run it on the main thread at every tick,
 * because each real change of the health or the food replaces what is shown.
 */
public class SprintBlock
{
    private static final int NO_SPRINT_FOOD = 6;

    private final Predicate<UUID> m_isThirsty;
    private final Set<UUID> m_blocked = new HashSet<>();

    /**
     * Create the block.
     *
     * @param _isThirsty tells if a player is thirsty
     */
    public SprintBlock(Predicate<UUID> _isThirsty)
    {
        this.m_isThirsty = _isThirsty;
    }

    /**
     * Run once for every connected player.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        Set<UUID> blocked = new HashSet<>();
        for (Player player : _players)
        {
            if (player.isDead())
            {
                continue;
            }
            if (Mortals.isMortal(player) && m_isThirsty.test(player.getUniqueId()))
            {
                block(player);
                blocked.add(player.getUniqueId());
            }
            else if (m_blocked.contains(player.getUniqueId()))
            {
                player.sendHealthUpdate();
            }
        }
        m_blocked.clear();
        m_blocked.addAll(blocked);
    }

    private static void block(Player _player)
    {
        if (_player.isSprinting())
        {
            _player.setSprinting(false);
        }
        int food = Math.min(_player.getFoodLevel(), NO_SPRINT_FOOD);
        _player.sendHealthUpdate(_player.getHealth(), food, Math.min(_player.getSaturation(), food));
    }
}
