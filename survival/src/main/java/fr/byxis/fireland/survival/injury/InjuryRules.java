package fr.byxis.fireland.survival.injury;

import java.util.function.DoubleSupplier;

/**
 * The rules of the falls, apart from the game: they receive the damage and the dice.
 */
public class InjuryRules
{
    private final InjurySettings m_settings;
    private final DoubleSupplier m_dice;

    /**
     * Create the rules.
     *
     * @param _settings the values of the file
     * @param _dice     gives a number from 0 included to 1 excluded
     */
    public InjuryRules(InjurySettings _settings, DoubleSupplier _dice)
    {
        this.m_settings = _settings;
        this.m_dice = _dice;
    }

    /**
     * Get the damage of a fall.
     *
     * @param _damage the damage of the game
     * @param _isSoft whether the player lands on a soft block
     * @return the damage to apply
     */
    public double damageOf(double _damage, boolean _isSoft)
    {
        return _damage * m_settings.fallDamage() * (_isSoft ? m_settings.softLanding() : 1);
    }

    /**
     * Throw the dice to know if a fall breaks a leg.
     *
     * @param _damage the damage of the fall
     * @return whether the leg breaks
     */
    public boolean isLegBroken(double _damage)
    {
        return m_dice.getAsDouble() < _damage * m_settings.breakChancePerDamage();
    }
}
