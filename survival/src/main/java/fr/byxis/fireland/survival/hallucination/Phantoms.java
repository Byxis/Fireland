package fr.byxis.fireland.survival.hallucination;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Creatures that only one player sees. They stare at the player, and vanish before the player can touch them, so they never
 * take the place of a real target. Run it on the main thread.
 */
public class Phantoms
{
    /** How often the phantoms turn their head, and vanish if they must. */
    public static final long PERIOD_TICKS = 2;

    /** Farther than any blow or click, even for a player who runs. */
    private static final double VANISHING_DISTANCE = 7;

    private final Illusions m_illusions;
    private final PhantomPlaces m_places;
    private final Duration m_time;
    private final Predicate<Player> m_isSick;
    private final InstantSource m_clock;
    private final Map<UUID, Phantom> m_phantoms = new HashMap<>();

    /**
     * Create the phantoms.
     *
     * @param _illusions shows them
     * @param _places    finds where they appear
     * @param _time      how long they stay at most
     * @param _isSick    tells if a player still imagines things
     * @param _clock     the current time
     */
    public Phantoms(Illusions _illusions, PhantomPlaces _places, Duration _time, Predicate<Player> _isSick,
                    InstantSource _clock)
    {
        this.m_illusions = _illusions;
        this.m_places = _places;
        this.m_time = _time;
        this.m_isSick = _isSick;
        this.m_clock = _clock;
    }

    /**
     * Show a phantom to a player.
     *
     * @param _player who sees it
     * @return false if there is no place for it around the player
     */
    public boolean appear(Player _player)
    {
        Optional<Location> place = m_places.find(_player);
        place.ifPresent(found -> m_phantoms.put(_player.getUniqueId(),
                new Phantom(m_illusions.show(_player, found), found, m_clock.instant().plus(m_time))));
        return place.isPresent();
    }

    /**
     * Tell if a player sees a phantom now.
     *
     * @param _player the player
     * @return false once it vanished
     */
    public boolean isSeenBy(Player _player)
    {
        return m_phantoms.containsKey(_player.getUniqueId());
    }

    /**
     * Turn each phantom towards its player, and make it vanish at the end of its time or when the player comes closer.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        Map<UUID, Phantom> remaining = new HashMap<>();
        for (Player player : _players)
        {
            Phantom phantom = m_phantoms.get(player.getUniqueId());
            if (phantom == null)
            {
                continue;
            }
            if (isStaying(phantom, player))
            {
                Location look = phantom.place().clone();
                look.setDirection(player.getLocation().subtract(look).toVector());
                m_illusions.turn(player, phantom.id(), look.getYaw());
                remaining.put(player.getUniqueId(), phantom);
            }
            else
            {
                m_illusions.hide(player, phantom.id());
            }
        }
        m_phantoms.clear();
        m_phantoms.putAll(remaining);
    }

    private boolean isStaying(Phantom _phantom, Player _player)
    {
        return m_isSick.test(_player) && m_clock.instant().isBefore(_phantom.end())
                && _player.getWorld().equals(_phantom.place().getWorld())
                && _player.getLocation().distance(_phantom.place()) > VANISHING_DISTANCE;
    }

    /**
     * A creature that one player sees.
     *
     * @param id    its number in the game of the player
     * @param place where it stands
     * @param end   when it vanishes
     */
    private record Phantom(int id, Location place, Instant end)
    {
    }
}
