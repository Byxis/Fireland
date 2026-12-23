package fr.byxis.fireland.survival.effect;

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
    BROKEN_LEG(PotionEffectType.OOZING);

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
            _player.addPotionEffect(new PotionEffect(m_carrier, PotionEffect.INFINITE_DURATION, 0, false, false, true));
        }
    }
}
