package fr.byxis.fireland.hub.moderation;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Which player each moderator watches through their eyes. The game stops when the player changes world, so this class starts
 * again after the arrival. Call every method on the main thread.
 */
public class Watches
{
    /** How often {@link #run} is called. */
    public static final long PERIOD_TICKS = 5;

    /**
     * The game of a moderator must know a player before it can show their view. A busy server needs several seconds, so it gives
     * up after ten.
     */
    private static final int LONGEST_WAIT = 40;
    private static final double NEAR_SQUARED = 16 * 16;

    private final StaffMode m_mode;
    private final BiPredicate<Player, Player> m_isShown;
    private final StaffTrace m_trace;
    private final Messages m_messages;
    private final Map<UUID, Watch> m_watches = new HashMap<>();

    /**
     * Create the list, without any watched player.
     *
     * @param _mode     who is in the staff mode
     * @param _isShown  tells if the game of the first player has received the second one
     * @param _trace    records who is watched
     * @param _messages the texts
     */
    public Watches(StaffMode _mode, BiPredicate<Player, Player> _isShown, StaffTrace _trace, Messages _messages)
    {
        this.m_mode = _mode;
        this.m_isShown = _isShown;
        this.m_trace = _trace;
        this.m_messages = _messages;
    }

    /**
     * Bring a moderator to a player, and show what this player sees. The moderator enters the staff mode if needed.
     *
     * @param _moderator the moderator
     * @param _target    the player
     */
    public void start(Player _moderator, Player _target)
    {
        if (_moderator.equals(_target))
        {
            m_messages.error(_moderator, HubMessage.STAFF_MODE_SELF);
            return;
        }
        if (!m_mode.isInside(_moderator.getUniqueId()))
        {
            m_mode.enter(_moderator);
        }
        if (m_mode.isInside(_moderator.getUniqueId()))
        {
            m_messages.info(_moderator, HubMessage.STAFF_MODE_WATCHING, Placeholder.unparsed("player", _target.getName()));
            remember(_moderator, _target);
            follow(_moderator, _target);
        }
    }

    /**
     * Get the player that a moderator watches.
     *
     * @param _moderator the moderator
     * @return the identifier of the player, or null
     */
    public @Nullable UUID targetOf(Player _moderator)
    {
        Watch watch = m_watches.get(_moderator.getUniqueId());
        return watch == null ? null : watch.target();
    }

    /**
     * Remember that a moderator clicked on a player to see through their eyes.
     *
     * @param _moderator the moderator
     * @param _target    the player
     */
    void remember(Player _moderator, Player _target)
    {
        if (m_mode.isInside(_moderator.getUniqueId()))
        {
            Watch previous = m_watches.put(_moderator.getUniqueId(), new Watch(_target.getUniqueId(), 0));
            if (previous == null || !previous.target().equals(_target.getUniqueId()))
            {
                m_trace.watch(_moderator, _target);
            }
        }
    }

    /**
     * Stop following a player, for example because the moderator asked for it.
     *
     * @param _moderator the moderator
     */
    void stop(Player _moderator)
    {
        m_watches.remove(_moderator.getUniqueId());
    }

    /**
     * Stop following a player when the moderator goes somewhere else by another way.
     *
     * @param _moderator the moderator
     * @param _arrival   where they go
     */
    void move(Player _moderator, Location _arrival)
    {
        UUID target = targetOf(_moderator);
        Player player = target == null ? null : Bukkit.getPlayer(target);
        if (player == null || !isNear(player, _arrival))
        {
            stop(_moderator);
        }
    }

    /**
     * Follow the watched players into another world, and forget those who died or left.
     */
    public void run()
    {
        for (UUID uuid : List.copyOf(m_watches.keySet()))
        {
            Player moderator = Bukkit.getPlayer(uuid);
            Player target = Bukkit.getPlayer(m_watches.get(uuid).target());
            if (moderator == null || !m_mode.isInside(uuid))
            {
                m_watches.remove(uuid);
            }
            else if (target == null)
            {
                m_watches.remove(uuid);
                m_messages.error(moderator, HubMessage.STAFF_MODE_WATCHED_LEFT);
            }
            else if (target.isDead())
            {
                m_watches.remove(uuid);
            }
            else
            {
                follow(moderator, target);
            }
        }
    }

    private void follow(Player _moderator, Player _target)
    {
        if (_moderator.getGameMode() != GameMode.SPECTATOR || _target.equals(_moderator.getSpectatorTarget()))
        {
            return;
        }
        Watch watch = m_watches.get(_moderator.getUniqueId());
        if (watch.checks() >= LONGEST_WAIT)
        {
            stop(_moderator);
        }
        else if (!isNear(_target, _moderator.getLocation()))
        {
            _moderator.teleport(_target.getLocation());
            m_watches.put(_moderator.getUniqueId(), watch.next());
        }
        else if (m_isShown.test(_moderator, _target))
        {
            m_watches.put(_moderator.getUniqueId(), new Watch(watch.target(), 0));
            _moderator.setSpectatorTarget(_target);
        }
        else
        {
            m_watches.put(_moderator.getUniqueId(), watch.next());
        }
    }

    private static boolean isNear(Player _player, Location _place)
    {
        return _player.getWorld().equals(_place.getWorld())
                && _player.getLocation().distanceSquared(_place) < NEAR_SQUARED;
    }

    private record Watch(UUID target, int checks)
    {
        private Watch next()
        {
            return new Watch(target, checks + 1);
        }
    }
}
