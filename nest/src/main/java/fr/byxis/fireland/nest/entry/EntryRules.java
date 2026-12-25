package fr.byxis.fireland.nest.entry;

import fr.byxis.fireland.nest.definition.EntryCondition;
import fr.byxis.fireland.nest.definition.Nest;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * Who may enter a nest. The state of the group is not checked here.
 */
public class EntryRules
{
    private final Duration m_cooldown;

    /**
     * Create the rules.
     *
     * @param _cooldown how long a player waits after a success, when the nest does not say it
     */
    public EntryRules(Duration _cooldown)
    {
        this.m_cooldown = _cooldown;
    }

    /**
     * Check a player who wants to open a group.
     *
     * @param _nest    the nest
     * @param _visitor the player
     * @param _now     the current date
     * @return the first reason to refuse, or empty if the player may enter
     */
    public Optional<Refusal> refuseLeader(Nest _nest, Visitor _visitor, Instant _now)
    {
        if (!_nest.isOpen())
        {
            return Optional.of(Refusal.Reason.CLOSED);
        }
        if (!_nest.opening().isOpenAt(_now))
        {
            return Optional.of(Refusal.Reason.NOT_TODAY);
        }
        if (_visitor.faction().isEmpty())
        {
            return Optional.of(Refusal.Reason.NO_FACTION);
        }
        return refuse(_nest, _visitor, true, _now);
    }

    /**
     * Check a player who wants to join a group. The day does not matter, because the group is already inside.
     *
     * @param _nest    the nest
     * @param _visitor the player
     * @param _leader  the leader of the group
     * @param _now     the current date
     * @return the first reason to refuse, or empty if the player may enter
     */
    public Optional<Refusal> refuseGuest(Nest _nest, Visitor _visitor, UUID _leader, Instant _now)
    {
        if (!_visitor.faction().contains(_leader))
        {
            return Optional.of(Refusal.Reason.OTHER_FACTION);
        }
        return refuse(_nest, _visitor, false, _now);
    }

    private Optional<Refusal> refuse(Nest _nest, Visitor _visitor, boolean _isLeader, Instant _now)
    {
        if (_visitor.isInNest())
        {
            return Optional.of(Refusal.Reason.ALREADY_INSIDE);
        }
        if (!_visitor.hasPermission())
        {
            return Optional.of(Refusal.Reason.NO_PERMISSION);
        }
        if (_visitor.isFighting())
        {
            return Optional.of(Refusal.Reason.FIGHTING);
        }
        Duration left = timeLeft(_nest, _visitor.lastSuccess(), _now);
        if (left.isPositive())
        {
            return Optional.of(new Refusal.Waiting(left));
        }
        return _nest.conditions().stream()
                .filter(condition -> _isLeader || condition.who() == EntryCondition.Audience.ALL)
                .filter(condition -> !isFulfilled(condition, _visitor))
                .findFirst().map(Refusal.Condition::new);
    }

    /**
     * Calculate how long a player still waits after a success.
     *
     * @param _nest        the nest
     * @param _lastSuccess when the player last succeeded there, or null
     * @param _now         the current date
     * @return the time left, zero or less if the player does not wait
     */
    public Duration timeLeft(Nest _nest, @Nullable Instant _lastSuccess, Instant _now)
    {
        if (_lastSuccess == null)
        {
            return Duration.ZERO;
        }
        Duration cooldown = _nest.opening().cooldown() == null ? m_cooldown : _nest.opening().cooldown();
        return Duration.between(_now, _lastSuccess.plus(cooldown));
    }

    private static boolean isFulfilled(EntryCondition _condition, Visitor _visitor)
    {
        return switch (_condition)
        {
            case EntryCondition.Level level -> _visitor.level() >= level.minimum();
            case EntryCondition.Item item -> _visitor.hasItem().test(item.item());
        };
    }
}
