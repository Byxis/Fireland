package fr.byxis.fireland.world.stash;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.world.WorldMessage;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * One player who digs one stash, without moving.
 */
class Digging extends BukkitRunnable
{
    static final long PERIOD_TICKS = 10;

    private static final int STEPS_PER_SECOND = 2;
    private static final int PERCENT = 100;
    private static final int PARTICLES = 12;
    private static final double SPREAD = 0.3;
    /** Smaller than a step, and larger than a small push. */
    private static final double TOLERANCE_SQUARED = 0.25;

    private final Diggings m_diggings;
    private final Messages m_messages;
    private final Player m_player;
    private final StashPlace m_place;
    private final Location m_origin;
    private final int m_steps;
    private int m_done;

    Digging(Diggings _diggings, Messages _messages, Player _player, StashPlace _place, int _seconds)
    {
        this.m_diggings = _diggings;
        this.m_messages = _messages;
        this.m_player = _player;
        this.m_place = _place;
        this.m_origin = _player.getLocation();
        this.m_steps = _seconds * STEPS_PER_SECOND;
    }

    @Override
    public void run()
    {
        if (!m_player.isConnected())
        {
            end();
        }
        else if (hasMoved() || !m_diggings.isPossible(m_player, m_place))
        {
            end();
            m_messages.error(m_player, WorldMessage.STASH_INTERRUPTED);
        }
        else
        {
            dig();
        }
    }

    private boolean hasMoved()
    {
        Location current = m_player.getLocation();
        return m_player.isDead() || !current.getWorld().equals(m_origin.getWorld())
                || current.distanceSquared(m_origin) > TOLERANCE_SQUARED;
    }

    private void dig()
    {
        m_player.sendActionBar(m_messages.text(m_player, WorldMessage.STASH_PROGRESS,
                Placeholders.number("percent", (long) PERCENT * m_done / m_steps)));
        if (m_done == m_steps)
        {
            end();
            m_diggings.finish(m_player, m_place);
            return;
        }
        m_done++;
        Location top = m_place.top(m_origin.getWorld());
        m_player.swingMainHand();
        top.getWorld().playSound(top, Sound.BLOCK_GRAVEL_BREAK, SoundCategory.PLAYERS, 1, 1);
        top.getWorld().spawnParticle(Particle.BLOCK, top, PARTICLES, SPREAD, SPREAD, SPREAD,
                Material.COARSE_DIRT.createBlockData());
    }

    private void end()
    {
        cancel();
        m_diggings.forget(m_player);
    }
}
