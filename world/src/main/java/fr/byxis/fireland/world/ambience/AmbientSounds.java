package fr.byxis.fireland.world.ambience;

import fr.byxis.fireland.core.session.SessionStore;
import java.util.Collection;
import java.util.function.DoubleSupplier;
import org.bukkit.entity.Player;

/**
 * Play the ambient sound from time to time, at the same moment for every player who wants it.
 */
public class AmbientSounds
{
    private static final int PERCENT = 100;

    private final AmbientSoundSettings m_settings;
    private final SessionStore<Boolean> m_choices;
    private final DoubleSupplier m_dice;

    /**
     * Create the sounds.
     *
     * @param _settings when they are played
     * @param _choices  whether each connected player wants to hear them
     * @param _dice     gives a random number from 0 to 1, without 1
     */
    public AmbientSounds(AmbientSoundSettings _settings, SessionStore<Boolean> _choices, DoubleSupplier _dice)
    {
        this.m_settings = _settings;
        this.m_choices = _choices;
        this.m_dice = _dice;
    }

    /**
     * Draw once for everybody, and play the sound if the draw is won.
     *
     * @param _sky     the sky now
     * @param _players the connected players
     */
    public void run(Sky _sky, Collection<? extends Player> _players)
    {
        int chance = _sky.isNight() ? m_settings.nightChance() : m_settings.dayChance();
        if (m_dice.getAsDouble() * PERCENT < chance)
        {
            _players.stream()
                    .filter(player -> m_choices.find(player.getUniqueId()).orElse(false))
                    .forEach(player -> player.playSound(player.getLocation(), m_settings.sound(), 1, 1));
        }
    }
}
