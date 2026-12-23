package fr.byxis.fireland.common.travel;

import fr.byxis.fireland.common.CommonMessage;
import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.message.Messages;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * The wait of one player before a trip, checked each second.
 */
class Countdown extends BukkitRunnable
{
    /** The player is told every few seconds, then for each of the last ones. */
    private static final int REMINDER_SECONDS = 5;
    private static final int LAST_SECONDS = 3;
    /** Smaller than a step, and larger than what a push or a wave of water can do to a player who stands still. */
    private static final double TOLERANCE_SQUARED = 0.25;

    private final Travels m_travels;
    private final Messages m_messages;
    private final Player m_player;
    private final Trip m_trip;
    private final Location m_origin;
    private int m_secondsLeft;

    Countdown(Travels _travels, Messages _messages, Player _player, Trip _trip)
    {
        this.m_travels = _travels;
        this.m_messages = _messages;
        this.m_player = _player;
        this.m_trip = _trip;
        this.m_origin = _player.getLocation();
        this.m_secondsLeft = _trip.seconds();
    }

    @Override
    public void run()
    {
        if (!m_player.isConnected())
        {
            end();
        }
        else if (hasMoved())
        {
            stop();
            m_messages.error(m_player, CommonMessage.TRAVEL_CANCELLED);
        }
        else if (m_secondsLeft == 0)
        {
            end();
            m_messages.info(m_player, CommonMessage.TRAVEL_DEPARTURE);
            m_travels.leave(m_player, m_trip);
        }
        else if (m_trip.isAllowed().getAsBoolean())
        {
            remind();
            m_secondsLeft--;
        }
        else
        {
            stop();
        }
    }

    private boolean hasMoved()
    {
        Location current = m_player.getLocation();
        return m_player.isDead() || !current.getWorld().equals(m_origin.getWorld())
                || current.distanceSquared(m_origin) > TOLERANCE_SQUARED;
    }

    private void remind()
    {
        if (m_secondsLeft % REMINDER_SECONDS == 0 || m_secondsLeft <= LAST_SECONDS)
        {
            m_messages.info(m_player, CommonMessage.TRAVEL_COUNTDOWN, Placeholders.number("seconds", m_secondsLeft));
        }
    }

    private void stop()
    {
        end();
        m_player.stopSound(Travels.HELICOPTER);
    }

    private void end()
    {
        cancel();
        m_travels.forget(m_player);
    }
}
