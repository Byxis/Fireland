package fr.byxis.fireland.survival.mask;

import fr.byxis.fireland.survival.effect.Mortals;
import fr.byxis.fireland.survival.infection.InfectionKind;
import fr.byxis.fireland.survival.infection.Infections;
import java.util.Collection;
import org.bukkit.entity.Player;

/**
 * Hurt and expose the players who breathe spores every second. Run it on the main thread.
 */
public class SporeTask
{
    /** How often the task runs. */
    public static final long PERIOD_TICKS = 20;

    private final SporeCloud m_spores;
    private final Masks m_masks;
    private final Infections m_infections;
    private final double m_damage;

    /**
     * Create the task.
     *
     * @param _spores     tells where the spores are
     * @param _masks      protects the players
     * @param _infections infects them
     * @param _damage     the damage of each second
     */
    public SporeTask(SporeCloud _spores, Masks _masks, Infections _infections, double _damage)
    {
        this.m_spores = _spores;
        this.m_masks = _masks;
        this.m_infections = _infections;
        this.m_damage = _damage;
    }

    /**
     * Run once for every connected player. The staff in creative or spectator mode, and who is already infected, are left out.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        for (Player player : _players)
        {
            if (Mortals.isMortal(player) && !player.isDead() && !player.isInvulnerable()
                    && !m_infections.isInfected(player.getUniqueId()) && m_spores.contains(player.getLocation()))
            {
                breathe(player);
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
