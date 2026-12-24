package fr.byxis.fireland.common.travel;

import fr.byxis.fireland.common.CommonMessage;
import fr.byxis.fireland.core.message.Messages;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * The teleports that ask a player to wait without moving. A player waits for one trip at a time, whichever module started
 * it, so the whole plugin shares one object. Call every method on the main thread.
 */
public class Travels
{
    static final Sound HELICOPTER = Sound.sound(Key.key("gun.hub.helico"), Sound.Source.MASTER, 0.1f, 1);
    static final long TICKS_PER_SECOND = 20;

    private final Plugin m_plugin;
    private final Messages m_messages;
    private final Map<UUID, Countdown> m_countdowns = new HashMap<>();

    /**
     * Create the service.
     *
     * @param _plugin   the plugin that owns the countdowns
     * @param _messages the texts
     */
    public Travels(Plugin _plugin, Messages _messages)
    {
        this.m_plugin = _plugin;
        this.m_messages = _messages;
    }

    /**
     * Start a trip. A player in creative or spectator mode leaves at once.
     *
     * @param _player who leaves
     * @param _trip   where and when
     */
    public void start(Player _player, Trip _trip)
    {
        if (isTraveling(_player))
        {
            m_messages.error(_player, CommonMessage.TRAVEL_ALREADY_STARTED);
        }
        else if (_player.getGameMode().isInvulnerable() || _trip.seconds() == 0)
        {
            leave(_player, _trip);
        }
        else if (_trip.isAllowed().getAsBoolean())
        {
            Countdown countdown = new Countdown(this, m_messages, _player, _trip);
            m_countdowns.put(_player.getUniqueId(), countdown);
            _player.playSound(HELICOPTER);
            countdown.runTaskTimer(m_plugin, 0, TICKS_PER_SECOND);
        }
    }

    /**
     * Tell if a player waits for a trip.
     *
     * @param _player the player
     * @return whether another trip would be refused
     */
    public boolean isTraveling(Player _player)
    {
        return m_countdowns.containsKey(_player.getUniqueId());
    }

    /**
     * Cancel the trip that a player waits for, without a message. Nothing happens if there is none.
     *
     * @param _player the player
     */
    public void cancel(Player _player)
    {
        Countdown countdown = m_countdowns.get(_player.getUniqueId());
        if (countdown != null)
        {
            countdown.stop();
        }
    }

    void leave(Player _player, Trip _trip)
    {
        if (!_trip.isAllowed().getAsBoolean())
        {
            return;
        }
        if (_player.teleport(_trip.destination()))
        {
            _trip.onArrival().run();
        }
        else
        {
            m_messages.error(_player, CommonMessage.TRAVEL_FAILED);
        }
    }

    void forget(Player _player)
    {
        m_countdowns.remove(_player.getUniqueId());
    }
}
