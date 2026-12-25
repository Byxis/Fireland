package fr.byxis.fireland.survival.vitals;

import fr.byxis.fireland.survival.effect.Mortals;
import fr.byxis.fireland.survival.infection.Infections;
import java.util.Collection;
import java.util.function.ObjDoubleConsumer;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * Make the players with little health hear their heart and see a red edge. Run it on the main thread.
 */
public class LowHealthTask
{
    /** How often the task runs. */
    public static final long PERIOD_TICKS = 20;

    private static final String HEARTBEAT = "minecraft:entity.player.heartbeat";
    private static final double THRESHOLD = 7;
    /** The health missing under the threshold from which the screen reddens. */
    private static final double FIRST_REDNESS = 0.7;

    private final Infections m_infections;
    private final ObjDoubleConsumer<Player> m_redScreen;

    /**
     * Create the task.
     *
     * @param _infections tells who is infected, because the infection reddens their screen itself
     * @param _redScreen  reddens the edge of the screen of a player, from 0 to 1
     */
    public LowHealthTask(Infections _infections, ObjDoubleConsumer<Player> _redScreen)
    {
        this.m_infections = _infections;
        this.m_redScreen = _redScreen;
    }

    /**
     * Run once for every connected player. The staff in creative or spectator mode sees and hears nothing.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        for (Player player : _players)
        {
            boolean isSuffering = Mortals.isMortal(player) && !player.isDead();
            double missing = isSuffering ? THRESHOLD - player.getHealth() : 0;
            if (missing > 0)
            {
                player.playSound(player.getLocation(), HEARTBEAT, SoundCategory.MASTER,
                        (float) (missing / THRESHOLD), 1);
            }
            if (!isSuffering || !m_infections.isInfected(player.getUniqueId()))
            {
                m_redScreen.accept(player, rednessOf(missing));
            }
        }
    }

    private static double rednessOf(double _missing)
    {
        return _missing <= FIRST_REDNESS ? 0 : 1 - FIRST_REDNESS / _missing;
    }
}
