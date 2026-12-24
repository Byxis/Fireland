package fr.byxis.fireland.survival.hallucination;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Footsteps that come closer behind a player, and stop as soon as the player turns around. Run it on the main thread.
 */
public class Footsteps
{
    /** The time between two steps. */
    public static final long PERIOD_TICKS = 6;

    private static final int STEPS = 10;
    private static final double START_DISTANCE = 9;
    private static final double NEAREST_DISTANCE = 2.5;
    private static final double STEP_LENGTH = 1.3;
    /** The cosine of the angle under which the player would see who walks. */
    private static final double SIGHT = 0.3;

    private final Illusions m_illusions;
    private final Predicate<Player> m_isSick;
    private final Map<UUID, Walk> m_walks = new HashMap<>();

    /**
     * Create the footsteps.
     *
     * @param _illusions plays them
     * @param _isSick    tells if a player still imagines things
     */
    public Footsteps(Illusions _illusions, Predicate<Player> _isSick)
    {
        this.m_illusions = _illusions;
        this.m_isSick = _isSick;
    }

    /**
     * Make someone walk behind a player.
     *
     * @param _player who hears it
     */
    public void start(Player _player)
    {
        Location behind = _player.getLocation().subtract(facing(_player).multiply(START_DISTANCE));
        m_walks.put(_player.getUniqueId(), new Walk(behind, STEPS));
    }

    /**
     * Tell if a player hears footsteps now.
     *
     * @param _player the player
     * @return false once they stopped
     */
    public boolean isHeardBy(Player _player)
    {
        return m_walks.containsKey(_player.getUniqueId());
    }

    /**
     * Play the next step of each walk.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        Map<UUID, Walk> next = new HashMap<>();
        for (Player player : _players)
        {
            Walk walk = m_walks.get(player.getUniqueId());
            if (walk != null && m_isSick.test(player) && isUnseen(player, walk.place()))
            {
                Location step = stepTowards(player, walk.place());
                m_illusions.playStep(player, step);
                if (walk.stepsLeft() > 1)
                {
                    next.put(player.getUniqueId(), new Walk(step, walk.stepsLeft() - 1));
                }
            }
        }
        m_walks.clear();
        m_walks.putAll(next);
    }

    private static boolean isUnseen(Player _player, Location _place)
    {
        if (!_player.getWorld().equals(_place.getWorld()))
        {
            return false;
        }
        Vector way = wayTo(_player, _place);
        return way.length() > NEAREST_DISTANCE && facing(_player).dot(way.normalize().multiply(-1)) < SIGHT;
    }

    private static Location stepTowards(Player _player, Location _place)
    {
        Location step = _place.clone().add(wayTo(_player, _place).normalize().multiply(STEP_LENGTH));
        step.setY(_player.getLocation().getY());
        return step;
    }

    private static Vector wayTo(Player _player, Location _place)
    {
        return _player.getLocation().subtract(_place).toVector().setY(0);
    }

    private static Vector facing(Player _player)
    {
        Location place = _player.getLocation();
        place.setPitch(0);
        return place.getDirection();
    }

    /**
     * Someone who walks.
     *
     * @param place     where the last step was
     * @param stepsLeft how many steps remain
     */
    private record Walk(Location place, int stepsLeft)
    {
    }
}
