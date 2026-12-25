package fr.byxis.fireland.survival.mask;

import fr.byxis.fireland.survival.effect.Mortals;
import fr.byxis.fireland.survival.infection.InfectionKind;
import fr.byxis.fireland.survival.infection.Infections;
import java.util.Collection;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

/**
 * Hurt and expose the players who breathe spores every second, and show them the smoke. Run it on the main thread.
 */
public class SporeTask
{
    /** How often the task runs. */
    public static final long PERIOD_TICKS = 20;

    private final SporeCloud m_spores;
    private final Masks m_masks;
    private final Infections m_infections;
    private final Consumer<Player> m_smoke;
    private final double m_damage;

    /**
     * Create the task.
     *
     * @param _spores     tells where the spores are
     * @param _masks      protects the players
     * @param _infections infects them
     * @param _smoke      shows the smoke for one second on the screen of a player
     * @param _damage     the damage of each second
     */
    public SporeTask(SporeCloud _spores, Masks _masks, Infections _infections, Consumer<Player> _smoke, double _damage)
    {
        this.m_spores = _spores;
        this.m_masks = _masks;
        this.m_infections = _infections;
        this.m_smoke = _smoke;
        this.m_damage = _damage;
    }

    /**
     * Run once for every connected player. The staff in creative or spectator mode is left out. Who is already infected only sees the
     * smoke, and a gas mask hides it: once worn out, its own glass is green.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        for (Player player : _players)
        {
            if (Mortals.isMortal(player) && !player.isDead() && m_spores.contains(player.getLocation()))
            {
                if (!m_masks.isFiltering(player) && !m_masks.isWearingGasMask(player))
                {
                    m_smoke.accept(player);
                }
                if (!player.isInvulnerable() && !m_infections.isInfected(player.getUniqueId()))
                {
                    breathe(player);
                }
            }
        }
    }

    private void breathe(Player _player)
    {
        if (m_masks.isFiltering(_player))
        {
            m_masks.wearOut(_player);
            return;
        }
        _player.damage(m_damage);
        if (!_player.isDead())
        {
            m_infections.expose(_player, InfectionKind.MYCELIAL);
        }
    }
}
