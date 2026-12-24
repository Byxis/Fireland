package fr.byxis.fireland.survival.infection;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.function.DoubleSupplier;

/**
 * The rules of the infection, apart from the game: they receive the dice and the time, and return the new status.
 */
public class InfectionRules
{
    private final InfectionSettings m_settings;
    private final DoubleSupplier m_dice;

    /**
     * Create the rules.
     *
     * @param _settings the values of the file
     * @param _dice     gives a number from 0 included to 1 excluded
     */
    public InfectionRules(InfectionSettings _settings, DoubleSupplier _dice)
    {
        this.m_settings = _settings;
        this.m_dice = _dice;
    }

    /**
     * Tell if a player can catch an infection at all.
     *
     * @param _status the status of the player
     * @param _now    the current time
     * @return false if the player is already infected, or immune
     */
    public boolean isVulnerable(InfectionStatus _status, Instant _now)
    {
        return _status.infection().isEmpty() && !_status.isImmune(_now);
    }

    /**
     * Throw the dice for a player who was hit or who breathed spores.
     *
     * @param _protection what the armor removes from the chance, between 0 and 1
     * @return true if the player catches the infection
     */
    public boolean isCaught(double _protection)
    {
        return m_dice.getAsDouble() < m_settings.chance() * (1 - _protection);
    }

    /**
     * Give an infection, which starts now. It replaces the current one.
     *
     * @param _status the status before
     * @param _kind   the infection
     * @param _now    the current time
     * @return the status after
     */
    public InfectionStatus infect(InfectionStatus _status, InfectionKind _kind, Instant _now)
    {
        return _status.withInfection(new Infection(_kind, _now.plus(m_settings.of(_kind).duration()), false));
    }

    /**
     * Use a vaccine: a healthy player becomes immune, and an infected one gets the next infection.
     *
     * @param _status the status before
     * @param _now    the current time
     * @return the status after, or empty if the vaccine would do nothing
     */
    public Optional<InfectionStatus> vaccinate(InfectionStatus _status, Instant _now)
    {
        if (_status.infection().isPresent())
        {
            return _status.infection().flatMap(infection -> infection.kind().next())
                    .map(next -> infect(_status, next, _now));
        }
        return _status.isImmune(_now) ? Optional.empty()
                : Optional.of(new InfectionStatus(null, _now.plus(m_settings.immunity())));
    }

    /**
     * Tell if a berserker serum works. Each call throws the dice again.
     *
     * @return false if it infects the player
     */
    public boolean isSerumWorking()
    {
        return m_dice.getAsDouble() < m_settings.serumChance();
    }

    /**
     * Leave some time to an infected player who comes back, once for each infection.
     *
     * @param _status the status when the player left
     * @param _now    the current time
     * @return the status after, which is often the same
     */
    public InfectionStatus comeBack(InfectionStatus _status, Instant _now)
    {
        Instant earliest = _now.plus(m_settings.timeAtReturn());
        return _status.infection()
                .filter(infection -> !infection.isMinuteGiven() && infection.end().isBefore(earliest))
                .map(infection -> _status.withInfection(new Infection(infection.kind(), earliest, true)))
                .orElse(_status);
    }

    /**
     * Tell if an infection kills the player now.
     *
     * @param _infection the infection
     * @param _now       the current time
     * @return true from its end
     */
    public boolean isOver(Infection _infection, Instant _now)
    {
        return !_now.isBefore(_infection.end());
    }

    /**
     * Get how far an infection is.
     *
     * @param _infection the infection
     * @param _now       the current time
     * @return the time since its start. A player who came back late is as far as someone with the same time left
     */
    public Duration elapsed(Infection _infection, Instant _now)
    {
        Duration elapsed = m_settings.of(_infection.kind()).duration().minus(Duration.between(_now, _infection.end()));
        return elapsed.isNegative() ? Duration.ZERO : elapsed;
    }

    /**
     * Get how far an infection is, compared to its whole duration.
     *
     * @param _infection the infection
     * @param _now       the current time
     * @return a number from 0, at the start, to 1, at the death
     */
    public double progress(Infection _infection, Instant _now)
    {
        return Math.min(1, (double) elapsed(_infection, _now).toMillis()
                / m_settings.of(_infection.kind()).duration().toMillis());
    }

    /**
     * Tell if a sick player coughs. It happens more and more often. Each call throws the dice again.
     *
     * @param _progress how far the infection is, between 0 and 1
     * @return true if the others hear the player
     */
    public boolean isCoughing(double _progress)
    {
        return m_dice.getAsDouble() < 0.15 + 0.85 * _progress;
    }
}
