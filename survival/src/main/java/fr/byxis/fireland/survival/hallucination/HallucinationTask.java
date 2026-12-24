package fr.byxis.fireland.survival.hallucination;

import fr.byxis.fireland.survival.infection.InfectionRules;
import fr.byxis.fireland.survival.infection.Infections;
import java.time.InstantSource;
import java.util.Collection;
import org.bukkit.entity.Player;

/**
 * Throw the dice of the infected players every five seconds. Run it on the main thread.
 */
public class HallucinationTask
{
    /** How often the task runs. */
    public static final long PERIOD_TICKS = 100;

    private final Infections m_infections;
    private final InfectionRules m_infectionRules;
    private final HallucinationRules m_rules;
    private final Footsteps m_footsteps;
    private final Phantoms m_phantoms;
    private final InstantSource m_clock;

    /**
     * Create the task.
     *
     * @param _infections     the infected players
     * @param _infectionRules tells how far an infection is
     * @param _rules          the rules
     * @param _footsteps      the footsteps
     * @param _phantoms       the creatures
     * @param _clock          the current time
     */
    public HallucinationTask(Infections _infections, InfectionRules _infectionRules, HallucinationRules _rules,
                             Footsteps _footsteps, Phantoms _phantoms, InstantSource _clock)
    {
        this.m_infections = _infections;
        this.m_infectionRules = _infectionRules;
        this.m_rules = _rules;
        this.m_footsteps = _footsteps;
        this.m_phantoms = _phantoms;
        this.m_clock = _clock;
    }

    /**
     * Run once for every connected player. A player never imagines two things at once.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        for (Player player : _players)
        {
            if (m_infections.isSuffering(player) && !m_footsteps.isHeardBy(player) && !m_phantoms.isSeenBy(player))
            {
                m_infections.find(player.getUniqueId())
                        .map(infection -> m_infectionRules.progress(infection, m_clock.instant()))
                        .flatMap(m_rules::next)
                        .ifPresent(hallucination -> imagine(player, hallucination));
            }
        }
    }

    private void imagine(Player _player, Hallucination _hallucination)
    {
        if (_hallucination == Hallucination.FOOTSTEPS || !m_phantoms.appear(_player))
        {
            m_footsteps.start(_player);
        }
    }
}
