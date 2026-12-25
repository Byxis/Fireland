package fr.byxis.fireland.survival.effect;

import java.time.Duration;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * A state of the body shown as an effect of the player. The game has no custom effect, so each one borrows a vanilla effect
 * that the server does not use, and the resource pack gives it its name and its icon.
 */
public enum BodyEffect
{
    /** The player is thirsty. */
    THIRST(PotionEffectType.UNLUCK),
    /** The player is infected. */
    INFECTION(PotionEffectType.INFESTED),
    /** The player has a broken leg. */
    BROKEN_LEG(PotionEffectType.OOZING),
    /** A vaccine protects the player. */
    VACCINATED(PotionEffectType.LUCK);

    /** How far the shown time can be from the real one, because the effects stop while the player is away or the server lags. */
    private static final int TOLERANCE_TICKS = 40;
    private static final int MILLIS_PER_TICK = 50;

    private final PotionEffectType m_carrier;

    BodyEffect(PotionEffectType _carrier)
    {
        this.m_carrier = _carrier;
    }

    /**
     * Show or hide the effect. Call it again as often as needed: it only changes what differs, so it also gives back an
     * icon that milk removed.
     *
     * @param _player   the player
     * @param _isActive whether the player is in this state
     */
    public void display(Player _player, boolean _isActive)
    {
        PotionEffect current = _player.getPotionEffect(m_carrier);
        if (!_isActive)
        {
            if (current != null)
            {
                _player.removePotionEffect(m_carrier);
            }
        }
        else if (current == null || !current.isInfinite())
        {
            show(_player, PotionEffect.INFINITE_DURATION);
        }
    }

    /**
     * Show the effect with the time left, or hide it at the end. Call it again as often as needed: it corrects the time shown
     * by the game.
     *
     * @param _player the player
     * @param _left   how long the state still lasts, zero when the player is not in it
     */
    public void display(Player _player, Duration _left)
    {
        int ticks = (int) Math.ceilDiv(_left.toMillis(), MILLIS_PER_TICK);
        PotionEffect current = _player.getPotionEffect(m_carrier);
        if (ticks > 0 && current != null && !current.isInfinite()
                && Math.abs(current.getDuration() - ticks) <= TOLERANCE_TICKS)
        {
            return;
        }
        if (current != null)
        {
            _player.removePotionEffect(m_carrier);
        }
        if (ticks > 0)
        {
            show(_player, ticks);
        }
    }

    private void show(Player _player, int _ticks)
    {
        _player.addPotionEffect(new PotionEffect(m_carrier, _ticks, 0, false, false, true));
    }
}
