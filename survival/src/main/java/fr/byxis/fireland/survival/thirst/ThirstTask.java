package fr.byxis.fireland.survival.thirst;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.effect.BodyEffect;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Lower the thirst of the players every two seconds, show it in the experience bar, and hurt the players who are
 * parched. Run it on the main thread.
 */
public class ThirstTask
{
    /** How often the task runs. */
    public static final long PERIOD_TICKS = 40;

    private static final int SLOWNESS_TICKS = 80;
    private static final int RUNS_BETWEEN_REMINDERS = 10;
    private static final double MINIMUM_WALK = 0.1;

    private final SessionStore<Thirst> m_store;
    private final ThirstRules m_rules;
    private final Messages m_messages;
    private final InstantSource m_clock;
    private final Map<UUID, Location> m_lastPlaces = new HashMap<>();
    private int m_runs;

    /**
     * Create the task.
     *
     * @param _store    the thirst of the connected players
     * @param _rules    the rules
     * @param _messages the texts
     * @param _clock    the current time
     */
    public ThirstTask(SessionStore<Thirst> _store, ThirstRules _rules, Messages _messages, InstantSource _clock)
    {
        this.m_store = _store;
        this.m_rules = _rules;
        this.m_messages = _messages;
        this.m_clock = _clock;
    }

    /**
     * Run once for every connected player. The staff in creative or spectator mode is left out.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        Map<UUID, Location> places = new HashMap<>();
        boolean isReminder = m_runs++ % RUNS_BETWEEN_REMINDERS == 0;
        Instant now = m_clock.instant();
        for (Player player : _players)
        {
            places.put(player.getUniqueId(), player.getLocation());
            if (isAffected(player) && m_store.find(player.getUniqueId()).isPresent())
            {
                apply(player, m_store.update(player.getUniqueId(), thirst -> m_rules.move(thirst, movementOf(player))),
                        isReminder, now);
            }
        }
        m_lastPlaces.clear();
        m_lastPlaces.putAll(places);
    }

    private void apply(Player _player, Thirst _thirst, boolean _isReminder, Instant _now)
    {
        _player.setExp((float) (_thirst.level() / Thirst.MAXIMUM));
        BodyEffect.THIRST.display(_player, m_rules.isThirsty(_thirst));
        if (m_rules.isParched(_thirst))
        {
            _player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, SLOWNESS_TICKS, 0, false, false));
            if (_player.getHealth() > 1)
            {
                _player.damage(1);
            }
            if (_isReminder)
            {
                m_messages.info(_player, SurvivalMessage.THIRSTY);
            }
        }
        if (m_rules.isPurificationReady(_thirst, _now))
        {
            m_store.update(_player.getUniqueId(), thirst -> thirst.withNextPurification(null));
            m_messages.info(_player, SurvivalMessage.PURIFICATION_READY);
        }
    }

    /**
     * Tell if the thirst acts on a player. It leaves the staff in creative or spectator mode alone.
     *
     * @param _player the player
     * @return true in survival and adventure mode
     */
    static boolean isAffected(Player _player)
    {
        return _player.getGameMode() == GameMode.SURVIVAL || _player.getGameMode() == GameMode.ADVENTURE;
    }

    /**
     * Tell how a player moved since the last run.
     *
     * @param _player the player
     * @return the movement
     */
    Movement movementOf(Player _player)
    {
        if (_player.isSprinting() || _player.isSwimming() || _player.isClimbing())
        {
            return _player.isOnGround() ? Movement.RUNNING : Movement.RUNNING_IN_AIR;
        }
        Location last = m_lastPlaces.get(_player.getUniqueId());
        Location now = _player.getLocation();
        boolean hasWalked = last != null && last.getWorld().equals(now.getWorld())
                && Math.hypot(now.getX() - last.getX(), now.getZ() - last.getZ()) >= MINIMUM_WALK;
        return hasWalked ? Movement.WALKING : Movement.STILL;
    }
}
