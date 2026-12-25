package fr.byxis.fireland.nest;

import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.entry.EntryRules;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.file.Nests;
import fr.byxis.fireland.nest.reward.Completion;
import fr.byxis.fireland.nest.reward.Rewards;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Optional;
import java.util.UUID;

/**
 * Tells the other modules where a player stands with each nest.
 */
public class NestStatuses
{
    private final Nests m_nests;
    private final ExpeditionService m_expeditions;
    private final Rewards m_rewards;
    private final EntryRules m_rules;
    private final Duration m_rewardDelay;
    private final InstantSource m_clock;

    /**
     * Create the service.
     *
     * @param _nests       the nests
     * @param _expeditions the groups
     * @param _rewards     what the players already did
     * @param _rules       the wait after a success
     * @param _rewardDelay how long before the same nest gives its tokens again
     * @param _clock       the current time
     */
    public NestStatuses(Nests _nests, ExpeditionService _expeditions, Rewards _rewards, EntryRules _rules, Duration _rewardDelay,
            InstantSource _clock)
    {
        this.m_nests = _nests;
        this.m_expeditions = _expeditions;
        this.m_rewards = _rewards;
        this.m_rules = _rules;
        this.m_rewardDelay = _rewardDelay;
        this.m_clock = _clock;
    }

    /**
     * Get where a player stands.
     *
     * @param _player a connected player
     * @param _nest   the identifier of the nest
     * @return the status, or empty if no nest has this identifier or if its file has a mistake
     */
    public Optional<NestStatus> of(UUID _player, String _nest)
    {
        return m_nests.find(_nest).map(nest -> read(_player, nest, m_clock.instant()));
    }

    private NestStatus read(UUID _player, Nest _nest, Instant _now)
    {
        Optional<Completion> completion = m_rewards.completionsOf(_player).in(_nest.id());
        Duration entryIn = atLeastZero(m_rules.timeLeft(_nest, completion.map(Completion::lastSuccess).orElse(null), _now));
        Duration tokensIn = atLeastZero(completion.map(Completion::lastReward)
                .map(last -> Duration.between(_now, last.plus(m_rewardDelay))).orElse(Duration.ZERO));
        return new NestStatus(accessTo(_nest, entryIn, _now), entryIn, _nest.reward().tokens(), tokensIn);
    }

    private NestStatus.Access accessTo(Nest _nest, Duration _entryIn, Instant _now)
    {
        if (!_nest.isOpen() || !_nest.opening().isOpenAt(_now))
        {
            return NestStatus.Access.CLOSED;
        }
        if (_entryIn.isPositive())
        {
            return NestStatus.Access.WAITING;
        }
        return m_expeditions.in(_nest.id()).isPresent() ? NestStatus.Access.OCCUPIED : NestStatus.Access.FREE;
    }

    private static Duration atLeastZero(Duration _duration)
    {
        return _duration.isPositive() ? _duration : Duration.ZERO;
    }
}
