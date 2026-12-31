package fr.byxis.fireland.faction;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.faction.event.FactionCreatedEvent;
import fr.byxis.fireland.faction.event.FactionDisbandedEvent;
import fr.byxis.fireland.faction.event.MemberJoinedEvent;
import fr.byxis.fireland.faction.event.MemberLeftEvent;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * The life of the factions: who creates them, who is in them, with which role, and how they end. Every change is announced
 * with an event. Call it on the main thread.
 */
public class Memberships
{
    private final Factions m_factions;
    private final FactionRules m_rules;
    private final Wallet m_wallet;
    private final ToIntFunction<Player> m_levels;
    private final EventPublisher m_events;
    private final Clock m_clock;
    private final Rights m_rights;
    private final Invitations m_invitations;

    /**
     * Create the service.
     *
     * @param _factions the factions
     * @param _rules    the prices and the limits
     * @param _wallet   the pocket money, which pays a creation
     * @param _levels   gives the level of a connected player
     * @param _events   announces the changes
     * @param _clock    gives the date
     */
    public Memberships(Factions _factions, FactionRules _rules, Wallet _wallet, ToIntFunction<Player> _levels,
            EventPublisher _events, Clock _clock)
    {
        this.m_factions = _factions;
        this.m_rules = _rules;
        this.m_wallet = _wallet;
        this.m_levels = _levels;
        this.m_events = _events;
        this.m_clock = _clock;
        this.m_rights = new Rights(_factions);
        this.m_invitations = new Invitations(_rules.invitation(), _clock);
    }

    /**
     * Create a faction, whose player becomes the leader. The player pays it.
     *
     * @param _player the player
     * @param _name   the name of the faction
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> create(Player _player, String _name)
    {
        Optional<Refusal> refusal = refuseEntry(_player).or(() -> m_factions.refuseName(_name));
        if (refusal.isPresent())
        {
            return refusal;
        }
        if (!m_wallet.pay(_player, BigDecimal.valueOf(m_rules.creationPrice()), Reason.FACTION))
        {
            return Optional.of(Refusal.POCKET_EMPTY);
        }
        String name = FactionName.parse(_name).orElseThrow().text();
        Faction faction = Faction.found(m_factions.nextNumber(), name, _player.getUniqueId(), now());
        m_factions.put(faction);
        m_invitations.clear(_player.getUniqueId());
        m_events.publish(new FactionCreatedEvent(faction));
        return Optional.empty();
    }

    /**
     * Invite a player into the faction of a moderator or of the leader.
     *
     * @param _player who invites
     * @param _target who is invited
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> invite(Player _player, Player _target)
    {
        return m_rights.run(_player.getUniqueId(), Role.MODERATOR, faction ->
        {
            if (m_factions.factionOf(_target.getUniqueId()).isPresent())
            {
                return Optional.of(Refusal.TARGET_HAS_FACTION);
            }
            if (m_rules.isFull(faction))
            {
                return Optional.of(Refusal.FACTION_FULL);
            }
            m_invitations.add(_target.getUniqueId(), faction.id());
            return Optional.empty();
        });
    }

    /**
     * Get the factions that a player can join.
     *
     * @param _player the player
     * @return the factions whose invitation is still valid
     */
    public List<Faction> invitationsOf(UUID _player)
    {
        return m_invitations.of(_player).stream().map(m_factions::find).flatMap(Optional::stream).toList();
    }

    /**
     * Join a faction that invited the player. The other invitations are cancelled.
     *
     * @param _player  the player
     * @param _faction the faction
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> join(Player _player, Faction _faction)
    {
        Optional<Refusal> refusal = refuseEntry(_player);
        if (refusal.isPresent())
        {
            return refusal;
        }
        if (!m_invitations.of(_player.getUniqueId()).contains(_faction.id()))
        {
            return Optional.of(Refusal.NOT_INVITED);
        }
        return add(_player.getUniqueId(), _faction);
    }

    /**
     * Put a player in a faction without invitation, for the staff. The level of the player does not matter.
     *
     * @param _player  the player, connected or not
     * @param _faction the faction
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> add(UUID _player, Faction _faction)
    {
        if (m_factions.factionOf(_player).isPresent())
        {
            return Optional.of(Refusal.TARGET_HAS_FACTION);
        }
        if (m_rules.isFull(_faction))
        {
            return Optional.of(Refusal.FACTION_FULL);
        }
        Faction faction = _faction.withMember(_player, new Member(Role.MEMBER, now()));
        m_factions.put(faction);
        m_invitations.clear(_player);
        m_events.publish(new MemberJoinedEvent(faction, _player));
        return Optional.empty();
    }

    /**
     * Leave the faction. The leader has to give the leadership or to disband.
     *
     * @param _player the player
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> leave(Player _player)
    {
        return m_rights.run(_player.getUniqueId(), Role.MEMBER,
                faction -> remove(faction, _player.getUniqueId(), MemberLeftEvent.Reason.LEFT));
    }

    /**
     * Remove a player from the faction of a moderator or of the leader.
     *
     * @param _player who kicks
     * @param _target who is kicked, connected or not
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> kick(Player _player, UUID _target)
    {
        return m_rights.run(_player.getUniqueId(), Role.MODERATOR, faction ->
        {
            Optional<Role> target = faction.roleOf(_target);
            if (target.isEmpty())
            {
                return Optional.of(Refusal.NOT_A_MEMBER);
            }
            if (!faction.roleOf(_player.getUniqueId()).orElseThrow().canKick(target.get()))
            {
                return Optional.of(Refusal.CANNOT_KICK);
            }
            return remove(faction, _target, MemberLeftEvent.Reason.KICKED);
        });
    }

    /**
     * Remove a player from their faction, for the staff. A leader stays until someone else is the leader.
     *
     * @param _player the player, connected or not
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> kick(UUID _player)
    {
        return m_factions.factionOf(_player)
                .map(faction -> remove(faction, _player, MemberLeftEvent.Reason.KICKED))
                .orElse(Optional.of(Refusal.NOT_A_MEMBER));
    }

    /**
     * Change the role of someone in the faction of the leader. The leadership goes through
     * {@link #giveLeadership(Player, UUID)}.
     *
     * @param _player the leader
     * @param _target the member, connected or not
     * @param _role   the new role, which is not the one of a leader
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> changeRole(Player _player, UUID _target, Role _role)
    {
        if (_role == Role.LEADER)
        {
            throw new IllegalArgumentException("The leadership is given, it is not a promotion");
        }
        return changeMember(_player, _target, _role, faction -> faction.withMember(_target,
                faction.members().get(_target).withRole(_role)));
    }

    /**
     * Give the leadership to another member. The old leader becomes a moderator.
     *
     * @param _player the leader
     * @param _target the new leader, connected or not
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> giveLeadership(Player _player, UUID _target)
    {
        return changeMember(_player, _target, Role.LEADER, faction -> faction.withLeader(_target));
    }

    /**
     * Give the leadership of a faction to one of its members, for the staff.
     *
     * @param _player the new leader, connected or not
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> appoint(UUID _player)
    {
        return m_factions.factionOf(_player)
                .map(faction -> changeRole(faction, _player, Role.LEADER, found -> found.withLeader(_player)))
                .orElse(Optional.of(Refusal.NOT_A_MEMBER));
    }

    /**
     * Make a moderator a simple member again, for the staff. A leader stays until someone else is the leader.
     *
     * @param _player the moderator, connected or not
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> demote(UUID _player)
    {
        return m_factions.factionOf(_player)
                .map(faction -> faction.leader().equals(_player)
                        ? Optional.of(Refusal.LEADER_STAYS)
                        : changeRole(faction, _player, Role.MEMBER, found -> found.withMember(_player,
                                found.members().get(_player).withRole(Role.MEMBER))))
                .orElse(Optional.of(Refusal.NOT_A_MEMBER));
    }

    /**
     * Tell whether a player can end their faction.
     *
     * @param _player the player
     * @return why it is refused, or empty if the player is the leader
     */
    public Optional<Refusal> refuseDisband(Player _player)
    {
        return m_rights.run(_player.getUniqueId(), Role.LEADER, faction -> Optional.empty());
    }

    /**
     * End the faction of the leader. Its money is lost.
     *
     * @param _player the leader
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> disband(Player _player)
    {
        return m_rights.run(_player.getUniqueId(), Role.LEADER, faction ->
        {
            disband(faction);
            return Optional.empty();
        });
    }

    /**
     * End a faction, for the staff. Its money is lost.
     *
     * @param _faction the faction
     */
    public void disband(Faction _faction)
    {
        m_factions.remove(_faction);
        m_invitations.clearFaction(_faction.id());
        _faction.members().keySet().forEach(player -> recordDeparture(_faction, player, true));
        m_events.publish(new FactionDisbandedEvent(_faction));
        _faction.members().keySet().forEach(player -> m_events.publish(
                new MemberLeftEvent(_faction, player, MemberLeftEvent.Reason.DISBANDED)));
    }

    private Optional<Refusal> refuseEntry(Player _player)
    {
        if (m_factions.factionOf(_player.getUniqueId()).isPresent())
        {
            return Optional.of(Refusal.HAS_FACTION);
        }
        return m_levels.applyAsInt(_player) < m_rules.playerLevel()
                ? Optional.of(Refusal.LEVEL_TOO_LOW)
                : Optional.empty();
    }

    private Optional<Refusal> changeMember(Player _player, UUID _target, Role _role, UnaryOperator<Faction> _change)
    {
        return m_rights.run(_player.getUniqueId(), Role.LEADER, faction ->
        {
            if (_target.equals(_player.getUniqueId()))
            {
                return Optional.of(Refusal.ROLE_UNCHANGED);
            }
            return changeRole(faction, _target, _role, _change);
        });
    }

    private Optional<Refusal> changeRole(Faction _faction, UUID _target, Role _role, UnaryOperator<Faction> _change)
    {
        Optional<Role> current = _faction.roleOf(_target);
        if (current.isEmpty())
        {
            return Optional.of(Refusal.NOT_A_MEMBER);
        }
        if (current.get() == _role)
        {
            return Optional.of(Refusal.ROLE_UNCHANGED);
        }
        m_factions.put(_change.apply(_faction));
        return Optional.empty();
    }

    private Optional<Refusal> remove(Faction _faction, UUID _player, MemberLeftEvent.Reason _reason)
    {
        if (_faction.leader().equals(_player))
        {
            return Optional.of(Refusal.LEADER_STAYS);
        }
        Faction faction = _faction.withoutMember(_player);
        m_factions.put(faction);
        recordDeparture(faction, _player, _reason != MemberLeftEvent.Reason.LEFT);
        m_events.publish(new MemberLeftEvent(faction, _player, _reason));
        return Optional.empty();
    }

    private void recordDeparture(Faction _faction, UUID _player, boolean _isToTell)
    {
        m_factions.addDeparture(new Departure(_player, _faction.id(), _faction.name(), now(),
                _isToTell && Bukkit.getPlayer(_player) == null));
    }

    private Instant now()
    {
        return m_clock.instant().truncatedTo(ChronoUnit.SECONDS);
    }
}
