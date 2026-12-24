package fr.byxis.fireland.survival.injury;

import fr.byxis.fireland.survival.effect.BodyEffect;
import fr.byxis.fireland.survival.effect.Mortals;
import java.util.Collection;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Slow the players with a broken leg and shake their screen, without any damage. Run it on the main thread.
 */
public class InjuryTask
{
    /** How often the task runs. */
    public static final long PERIOD_TICKS = 20;

    /** Longer than the period, so the player never speeds up between two runs. */
    private static final int SLOWNESS_TICKS = 30;
    private static final int SLOWNESS_AMPLIFIER = 3;

    private final Injuries m_injuries;

    /**
     * Create the task.
     *
     * @param _injuries tells who has a broken leg
     */
    public InjuryTask(Injuries _injuries)
    {
        this.m_injuries = _injuries;
    }

    /**
     * Run once for every connected player. The staff in creative or spectator mode is left out.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        for (Player player : _players)
        {
            boolean isSuffering = Mortals.isMortal(player) && !player.isDead()
                    && m_injuries.isLegBroken(player.getUniqueId());
            BodyEffect.BROKEN_LEG.display(player, isSuffering);
            if (isSuffering)
            {
                player.addPotionEffect(
                        new PotionEffect(PotionEffectType.SLOWNESS, SLOWNESS_TICKS, SLOWNESS_AMPLIFIER, false, false));
                player.sendHurtAnimation(0);
            }
        }
    }
}
