package fr.byxis.fireland.hub.moderation;

import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Who watches the game instead of playing it. A moderator in the mode is a hidden spectator, whose inventory stays in place.
 * Call every method on the main thread.
 */
public class StaffMode
{
    /** How often {@link #run} is called. */
    public static final long PERIOD_TICKS = 20;

    private final Interruption m_interruption;
    private final ReturnPlaces m_places;
    private final ReturnPoints m_points;
    private final HiddenStaff m_hidden;
    private final StaffTrace m_trace;
    private final Messages m_messages;
    private final Logger m_logger;
    private final Set<UUID> m_inside = new HashSet<>();

    /**
     * Create the mode, without anybody inside.
     *
     * @param _interruption ends what a moderator was doing
     * @param _places       chooses where they come back to
     * @param _points       keeps it on them
     * @param _hidden       hides them
     * @param _trace        records the visits
     * @param _messages     the texts
     * @param _logger       reports a place that is lost
     */
    public StaffMode(Interruption _interruption, ReturnPlaces _places, ReturnPoints _points, HiddenStaff _hidden,
                     StaffTrace _trace, Messages _messages, Logger _logger)
    {
        this.m_interruption = _interruption;
        this.m_places = _places;
        this.m_points = _points;
        this.m_hidden = _hidden;
        this.m_trace = _trace;
        this.m_messages = _messages;
        this.m_logger = _logger;
    }

    /**
     * Tell if a player is in the mode.
     *
     * @param _player the identifier of the player
     * @return whether they watch the game
     */
    public boolean isInside(UUID _player)
    {
        return m_inside.contains(_player);
    }

    /**
     * Count the moderators in the mode.
     *
     * @return their number
     */
    public int count()
    {
        return m_inside.size();
    }

    /**
     * Bring a moderator into the mode. Nothing happens if they are already inside. Only a dead one must wait, because the game has
     * no place for them.
     *
     * @param _player the moderator
     */
    public void enter(Player _player)
    {
        if (isInside(_player.getUniqueId()))
        {
            return;
        }
        if (_player.isDead())
        {
            m_messages.error(_player, HubMessage.STAFF_MODE_DEAD);
            return;
        }
        m_trace.enter(_player);
        Optional<Location> exit = m_interruption.stopAll(_player);
        m_points.write(_player, Place.of(exit.orElseGet(() -> m_places.choose(_player))));
        m_hidden.hide(_player);
        _player.setGameMode(GameMode.SPECTATOR);
        if (_player.getGameMode() != GameMode.SPECTATOR)
        {
            m_points.remove(_player);
            m_hidden.show(_player);
            m_trace.leave(_player);
            m_messages.error(_player, HubMessage.STAFF_MODE_REFUSED);
            return;
        }
        m_inside.add(_player.getUniqueId());
        m_messages.success(_player, HubMessage.STAFF_MODE_ENTERED);
    }

    /**
     * End the mode of a moderator who asks for it.
     *
     * @param _player the moderator
     */
    public void leave(Player _player)
    {
        if (isInside(_player.getUniqueId()))
        {
            bringBack(_player);
        }
        else
        {
            m_messages.error(_player, HubMessage.STAFF_MODE_OUTSIDE);
        }
    }

    /**
     * Welcome a player who connects. They do not see the moderators in the mode. If the mode was not finished for them, because
     * they disconnected or because the server stopped, it ends now.
     *
     * @param _player the player
     */
    public void join(Player _player)
    {
        moderators().forEach(moderator -> m_hidden.hide(moderator, _player));
        if (m_points.isKept(_player))
        {
            m_inside.add(_player.getUniqueId());
            bringBack(_player);
        }
    }

    /**
     * Forget a player who disconnects. Their return point stays on them, for their next connection.
     *
     * @param _player the player
     */
    public void quit(Player _player)
    {
        m_inside.remove(_player.getUniqueId());
        m_trace.leave(_player);
    }

    /**
     * Forget everybody, for a server that stops.
     */
    public void quitAll()
    {
        moderators().forEach(this::quit);
    }

    /**
     * Follow the permissions: a moderator who lost theirs leaves the mode, and the others are hidden from the right players.
     */
    public void run()
    {
        for (Player moderator : moderators())
        {
            if (moderator.hasPermission(HubPermission.STAFF_MODE.path()))
            {
                m_hidden.hide(moderator);
            }
            else
            {
                bringBack(moderator);
            }
        }
    }

    /**
     * Get the moderators in the mode.
     *
     * @return the connected players who are inside
     */
    public List<Player> moderators()
    {
        return m_inside.stream().map(Bukkit::getPlayer).filter(player -> player != null).toList();
    }

    private void bringBack(Player _player)
    {
        ReturnPoint point = m_points.read(_player);
        _player.closeInventory();
        if (_player.getGameMode() == GameMode.SPECTATOR)
        {
            _player.setSpectatorTarget(null);
        }
        Optional<Location> place = m_places.find(_player, point);
        boolean isAtPlace = place.isPresent() && _player.teleport(place.get());
        if (!isAtPlace && !_player.teleport(m_places.respawnOf(_player)))
        {
            m_logger.log(Level.WARNING, "{0} could not be brought back from the staff mode", _player.getName());
            m_messages.error(_player, HubMessage.STAFF_MODE_STUCK);
            return;
        }
        _player.setVelocity(new Vector());
        _player.setFallDistance(0);
        m_inside.remove(_player.getUniqueId());
        m_trace.leave(_player);
        _player.setGameMode(point.mode());
        point.flight().giveTo(_player);
        m_points.remove(_player);
        m_hidden.show(_player);
        if (isAtPlace)
        {
            m_messages.success(_player, HubMessage.STAFF_MODE_LEFT);
        }
        else
        {
            m_logger.log(Level.WARNING, "The place where {0} entered the staff mode is lost", _player.getName());
            m_messages.error(_player, HubMessage.STAFF_MODE_PLACE_LOST);
        }
    }
}
