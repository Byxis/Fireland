package fr.byxis.fireland.hub.summary;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import java.util.function.Consumer;
import java.util.function.Function;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Tell a player who connects what waits for them. Only what needs an action or a warning is said.
 */
public class LoginSummary implements Listener
{
    private final Messages m_messages;
    private final Function<Player, Pending> m_reader;
    private final Consumer<Runnable> m_later;

    /**
     * Create the summary.
     *
     * @param _messages the texts
     * @param _reader   reads what waits for a player
     * @param _later    runs a task a moment later, after the other messages of the connection
     */
    public LoginSummary(Messages _messages, Function<Player, Pending> _reader, Consumer<Runnable> _later)
    {
        this.m_messages = _messages;
        this.m_reader = _reader;
        this.m_later = _later;
    }

    /**
     * Send the summary a moment after the connection, unless the player already left.
     *
     * @param _event the connection
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent _event)
    {
        Player player = _event.getPlayer();
        m_later.accept(() ->
        {
            if (player.isOnline())
            {
                send(player, m_reader.apply(player));
            }
        });
    }

    private void send(Player _player, Pending _pending)
    {
        if (_pending.readyCrafts() > 0)
        {
            m_messages.info(_player, HubMessage.SUMMARY_CRAFTS, number("count", _pending.readyCrafts()));
        }
        if (_pending.isBonusReady())
        {
            m_messages.info(_player, HubMessage.SUMMARY_BONUS);
        }
        else if (_pending.questsLeft() > 0)
        {
            m_messages.info(_player, HubMessage.SUMMARY_QUESTS, number("count", _pending.questsLeft()));
        }
        if (_pending.bounty() > 0)
        {
            m_messages.info(_player, HubMessage.SUMMARY_BOUNTY, number("money", _pending.bounty()));
        }
    }
}
