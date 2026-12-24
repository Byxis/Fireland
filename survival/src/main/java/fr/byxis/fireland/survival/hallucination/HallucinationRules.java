package fr.byxis.fireland.survival.hallucination;

import java.util.Optional;
import java.util.function.DoubleSupplier;

/**
 * When an infected player imagines something, apart from the game.
 */
public class HallucinationRules
{
    private final HallucinationSettings m_settings;
    private final DoubleSupplier m_dice;

    /**
     * Create the rules.
     *
     * @param _settings the values of the file
     * @param _dice     gives a number from 0 included to 1 excluded
     */
    public HallucinationRules(HallucinationSettings _settings, DoubleSupplier _dice)
    {
        this.m_settings = _settings;
        this.m_dice = _dice;
    }

    /**
     * Throw the dice for an infected player. The worse the infection, the higher the chance.
     *
     * @param _progress how far the infection is, between 0 and 1
     * @return what the player imagines now, which is often nothing
     */
    public Optional<Hallucination> next(double _progress)
    {
        if (!m_settings.isEnabled() || _progress < m_settings.start() || m_dice.getAsDouble() >= chanceAt(_progress))
        {
            return Optional.empty();
        }
        return Optional.of(m_dice.getAsDouble() < m_settings.phantomShare()
                ? Hallucination.PHANTOM : Hallucination.FOOTSTEPS);
    }

    private double chanceAt(double _progress)
    {
        double sinceStart = (_progress - m_settings.start()) / (1 - m_settings.start());
        return m_settings.firstChance() + (m_settings.lastChance() - m_settings.firstChance()) * sinceStart;
    }
}
