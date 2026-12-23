package fr.byxis.fireland.survival.thirst;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.function.DoubleSupplier;

/**
 * The rules of the thirst, apart from the game: they receive the dice and the time, and return the new thirst.
 */
public class ThirstRules
{
    private final ThirstSettings m_settings;
    private final DoubleSupplier m_dice;

    /**
     * Create the rules.
     *
     * @param _settings the values of the file
     * @param _dice     gives a number from 0 included to 1 excluded
     */
    public ThirstRules(ThirstSettings _settings, DoubleSupplier _dice)
    {
        this.m_settings = _settings;
        this.m_dice = _dice;
    }

    /**
     * Lower the gauge after two seconds of a movement.
     *
     * @param _thirst   the thirst before
     * @param _movement what the player did
     * @return the thirst after
     */
    public Thirst move(Thirst _thirst, Movement _movement)
    {
        return _thirst.withLevel(_thirst.level() - m_settings.losses().get(_movement));
    }

    /**
     * Drink a bottle.
     *
     * @param _thirst  the thirst before
     * @param _isClean whether the water is clean
     * @return the thirst after
     */
    public Thirst drink(Thirst _thirst, boolean _isClean)
    {
        return _thirst.withLevel(_thirst.level() + (_isClean ? m_settings.cleanWater() : m_settings.dirtyWater()));
    }

    /**
     * Tell what a dirty bottle does besides the thirst. Each call throws the dice again.
     *
     * @return whether the player gets the Wither effect, and whether they get infected
     */
    public DirtyWater throwDirtyWater()
    {
        boolean isWithered = m_dice.getAsDouble() < m_settings.witherChance();
        boolean isInfected = m_dice.getAsDouble() < m_settings.infectionChance();
        return new DirtyWater(isWithered, isInfected);
    }

    /**
     * Tell if the player is thirsty: no sprint, and the health no longer comes back.
     *
     * @param _thirst the thirst
     * @return true if the gauge is low
     */
    public boolean isThirsty(Thirst _thirst)
    {
        return _thirst.level() <= m_settings.thirstyAt();
    }

    /**
     * Tell if the player suffers from the thirst: slowness and damage.
     *
     * @param _thirst the thirst
     * @return true if the gauge is empty
     */
    public boolean isParched(Thirst _thirst)
    {
        return _thirst.level() <= 0;
    }

    /**
     * Purify a bottle for free, if the player is allowed to and the last time is long enough ago.
     *
     * @param _thirst the thirst before
     * @param _level  the best purification permission of the player, from 1 to 3, or 0 if they have none
     * @param _now    the current time
     * @return the thirst after, with the date of the next purification, or empty if the water stays dirty
     */
    public Optional<Thirst> purify(Thirst _thirst, int _level, Instant _now)
    {
        if (_level < 1 || _thirst.nextPurification() != null && _now.isBefore(_thirst.nextPurification()))
        {
            return Optional.empty();
        }
        Duration delay = m_settings.purificationDelays().get(Math.min(_level, ThirstSettings.PURIFICATION_LEVELS) - 1);
        return Optional.of(_thirst.withNextPurification(_now.plus(delay)));
    }

    /**
     * Tell if a purification that was waiting is ready now.
     *
     * @param _thirst the thirst
     * @param _now    the current time
     * @return true once, when the date of the next purification has passed
     */
    public boolean isPurificationReady(Thirst _thirst, Instant _now)
    {
        return _thirst.nextPurification() != null && !_now.isBefore(_thirst.nextPurification());
    }

    /**
     * What a dirty bottle does besides the thirst.
     *
     * @param isWithered whether the player gets the Wither effect
     * @param isInfected whether the player gets the first infection
     */
    public record DirtyWater(boolean isWithered, boolean isInfected)
    {
    }
}
