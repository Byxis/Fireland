package fr.byxis.fireland.common.protection;

import fr.byxis.fireland.common.CommonMessage;
import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * The players that nothing can hurt for a moment, whichever module protected them, so the whole plugin shares one object.
 * Nothing is saved: a player who disconnects loses the protection. Call every method on the main thread.
 */
public class Protections implements Listener
{
    /** How often {@link #run} is called. */
    public static final long PERIOD_TICKS = 20;

    private static final Duration REMINDER = Duration.ofSeconds(15);

    private final Messages m_messages;
    private final InstantSource m_clock;
    private final Map<UUID, Protection> m_protections = new HashMap<>();

    /**
     * Create the service, without any protected player.
     *
     * @param _messages the texts
     * @param _clock    the current time
     */
    public Protections(Messages _messages, InstantSource _clock)
    {
        this.m_messages = _messages;
        this.m_clock = _clock;
    }

    /**
     * Protect a player and tell them for how long. If they already have a protection that ends later, it stays.
     *
     * @param _player who is protected
     * @param _length for how long
     */
    public void start(Player _player, Duration _length)
    {
        Instant end = m_clock.instant().plus(_length);
        Protection current = m_protections.get(_player.getUniqueId());
        if (current == null || current.end().isBefore(end))
        {
            m_protections.put(_player.getUniqueId(), new Protection(end, _length.compareTo(REMINDER) <= 0));
            _player.setInvulnerable(true);
            show(_player, CommonMessage.PROTECTION_STARTED, _length);
        }
    }

    /**
     * End the protection of a player before its time, without a message. Nothing happens if there is none.
     *
     * @param _player the player
     */
    public void end(Player _player)
    {
        if (m_protections.remove(_player.getUniqueId()) != null)
        {
            _player.setInvulnerable(false);
        }
    }

    /**
     * Tell if a player is protected, and can therefore not hurt anyone.
     *
     * @param _player the player
     * @return whether the protection goes on
     */
    public boolean isProtected(Player _player)
    {
        return m_protections.containsKey(_player.getUniqueId());
    }

    /**
     * End the protections whose time is over, and remind the others once of the time left.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        Instant now = m_clock.instant();
        for (Player player : _players)
        {
            Protection protection = m_protections.get(player.getUniqueId());
            if (protection == null)
            {
                continue;
            }
            if (!protection.end().isAfter(now))
            {
                end(player);
                m_messages.error(player, CommonMessage.PROTECTION_ENDED);
            }
            else if (!protection.isReminded() && !protection.end().isAfter(now.plus(REMINDER)))
            {
                m_protections.put(player.getUniqueId(), new Protection(protection.end(), true));
                show(player, CommonMessage.PROTECTION_REMINDER, REMINDER);
            }
        }
    }

    private void show(Player _player, MessageKey _text, Duration _length)
    {
        _player.showTitle(Title.title(Component.empty(),
                m_messages.text(_player, _text, Placeholders.number("seconds", _length.toSeconds()))));
    }

    /**
     * Remove what a crash left on a player: the game saves that they are invulnerable, but not until when.
     *
     * @param _event the player who joins, before a module protects them
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent _event)
    {
        _event.getPlayer().setInvulnerable(false);
    }

    /**
     * End the protection of a player who leaves, before the game saves them.
     *
     * @param _event the player who leaves
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent _event)
    {
        end(_event.getPlayer());
    }

    /**
     * End the protection of a player who dies, for example in the void.
     *
     * @param _event the death
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent _event)
    {
        end(_event.getEntity());
    }

    /**
     * End the protection of a player who no longer needs it.
     *
     * @param _event the change to the creative or to the spectator mode
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent _event)
    {
        if (_event.getNewGameMode().isInvulnerable())
        {
            end(_event.getPlayer());
        }
    }

    private record Protection(Instant end, boolean isReminded)
    {
    }
}
