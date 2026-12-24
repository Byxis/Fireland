package fr.byxis.fireland.nest.expedition;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.nest.NestMessage;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.entry.Refusal;
import fr.byxis.fireland.nest.file.NestSettings;
import fr.byxis.fireland.nest.reward.GivenReward;
import fr.byxis.fireland.nest.reward.Rewards;
import fr.byxis.fireland.nest.wave.WaveSpawner;
import java.time.Instant;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * The only class that starts, finishes and stops an expedition. A nest holds one group at a time, and every way out goes
 * through one method that cleans everything. Call every method on the main thread.
 */
public class ExpeditionService
{
    private final NestSettings m_settings;
    private final NestWorld m_world;
    private final WaveSpawner m_waves;
    private final Rewards m_rewards;
    private final Exits m_exits;
    private final Revivals m_revivals;
    private final GroupMessages m_messages;
    private final EventPublisher m_events;
    private final BooleanSupplier m_isBloodMoon;
    private final InstantSource m_clock;
    private final Map<String, Expedition> m_expeditions = new HashMap<>();
    private boolean m_hasLeftovers;

    /**
     * Create the service, without any group.
     *
     * @param _settings    the limits
     * @param _world       the world of the nests
     * @param _waves       the monsters
     * @param _rewards     what a success gives
     * @param _exits       the way out
     * @param _revivals    the right to revive a friend
     * @param _messages    speaks to a group
     * @param _events      announces the expeditions to the other modules
     * @param _isBloodMoon tells whether the blood moon is up
     * @param _clock       the current time
     */
    public ExpeditionService(NestSettings _settings, NestWorld _world, WaveSpawner _waves, Rewards _rewards, Exits _exits,
            Revivals _revivals, GroupMessages _messages, EventPublisher _events, BooleanSupplier _isBloodMoon,
            InstantSource _clock)
    {
        this.m_settings = _settings;
        this.m_world = _world;
        this.m_waves = _waves;
        this.m_rewards = _rewards;
        this.m_exits = _exits;
        this.m_revivals = _revivals;
        this.m_messages = _messages;
        this.m_events = _events;
        this.m_isBloodMoon = _isBloodMoon;
        this.m_clock = _clock;
    }

    /**
     * Find the group of a nest.
     *
     * @param _nest the identifier of the nest
     * @return the group, or empty if the nest is free
     */
    public Optional<Expedition> in(String _nest)
    {
        return Optional.ofNullable(m_expeditions.get(_nest));
    }

    /**
     * Find the group of a player.
     *
     * @param _player the player
     * @return the group, or empty if the player has none
     */
    public Optional<Expedition> of(UUID _player)
    {
        return m_expeditions.values().stream().filter(group -> group.members().contains(_player)).findFirst();
    }

    /**
     * Create the group of a player who arrives in the hall.
     *
     * @param _player the new leader, who is in no group
     * @param _nest   the nest
     * @return why it is refused, or empty if the group exists
     */
    public Optional<Refusal> open(Player _player, Nest _nest)
    {
        if (m_expeditions.containsKey(_nest.id()))
        {
            return Optional.of(Refusal.Reason.OCCUPIED);
        }
        Expedition group = new Expedition(_nest, _player.getUniqueId(), m_settings, m_clock.instant());
        m_expeditions.put(_nest.id(), group);
        m_messages.welcome(_player, _nest);
        return Optional.empty();
    }

    /**
     * Tell if a group still accepts players.
     *
     * @param _group the group
     * @return why it does not, or empty if there is a place
     */
    public Optional<Refusal> refuseGuest(Expedition _group)
    {
        return switch (_group.state())
        {
            case HALL -> _group.isFull() ? Optional.of(Refusal.Reason.FULL) : Optional.empty();
            case CLOSED -> Optional.of(Refusal.Reason.INVITATION_OVER);
            default -> Optional.of(Refusal.Reason.STARTED);
        };
    }

    /**
     * Invite a player into a group. The invitation lasts as long as the group, and works once.
     *
     * @param _guest the player
     * @param _group the group
     * @return false if the player is already invited
     */
    public boolean invite(Player _guest, Expedition _group)
    {
        return _group.invite(_guest.getUniqueId());
    }

    /**
     * Add a player who arrives in the hall.
     *
     * @param _player the player, who is in no group
     * @param _group  the group
     * @return why it is refused, or empty if the player is a member
     */
    public Optional<Refusal> join(Player _player, Expedition _group)
    {
        Optional<Refusal> refusal = refuseGuest(_group);
        if (refusal.isEmpty())
        {
            add(_player, _group);
        }
        return refusal;
    }

    /**
     * Add a player by the will of the staff, even after the start. They follow the rules of the expedition like the others.
     *
     * @param _player the player, who is in no group
     * @param _group  the group
     * @return why it is refused, or empty if the player is a member
     */
    public Optional<Refusal> forceJoin(Player _player, Expedition _group)
    {
        if (_group.isFull())
        {
            return Optional.of(Refusal.Reason.FULL);
        }
        add(_player, _group);
        if (_group.isInProgress())
        {
            forbidRevival(_group);
        }
        return Optional.empty();
    }

    /**
     * Start the expedition of a group.
     *
     * @param _group      the group
     * @param _difficulty the choice of the leader
     * @return why it is refused, or empty if the expedition has started
     */
    public Optional<Refusal> start(Expedition _group, Difficulty _difficulty)
    {
        if (_group.state() != Expedition.State.HALL)
        {
            return Optional.of(Refusal.Reason.STARTED);
        }
        if (_difficulty == Difficulty.BLOOD_MOON && !m_isBloodMoon.getAsBoolean())
        {
            return Optional.of(Refusal.Reason.NO_BLOOD_MOON);
        }
        _group.start(_difficulty, m_clock.instant());
        m_waves.stopAll(_group.nest().id());
        m_world.start(_group.nest(), _difficulty);
        forbidRevival(_group);
        m_messages.tell(_group, NestMessage.EXPEDITION_STARTED);
        m_events.publish(new ExpeditionStartedEvent(_group.nest(), _difficulty, _group.participants()));
        return Optional.empty();
    }

    /**
     * Give the victory to the group of a nest. The rewards are given once, even after a side mission.
     *
     * @param _nest the identifier of the nest
     * @return false if no expedition is in progress there
     */
    public boolean finish(String _nest)
    {
        Expedition group = m_expeditions.get(_nest);
        if (group == null || !group.isInProgress())
        {
            return false;
        }
        Instant now = m_clock.instant();
        boolean isFirst = group.win(now);
        online(group).forEach(m_revivals::allow);
        m_messages.tellMinutes(group, NestMessage.EXPEDITION_WON, m_settings.chestsLimit().toMinutes());
        if (isFirst)
        {
            Map<UUID, GivenReward> rewards = new HashMap<>();
            for (Player member : online(group))
            {
                GivenReward reward = m_rewards.give(member, group.nest(), group.difficulty().orElseThrow(), now);
                rewards.put(member.getUniqueId(), reward);
                m_messages.reward(member, reward);
            }
            m_events.publish(new ExpeditionWonEvent(group.nest(), group.difficulty().orElseThrow(), group.participants(),
                    group.duration(now), rewards));
        }
        return true;
    }

    /**
     * Start the side mission of a nest, which stops the countdown of the way out.
     *
     * @param _nest the identifier of the nest
     * @return false if no group has just succeeded there, or if its expedition has already lasted too long
     */
    public boolean unfinish(String _nest)
    {
        Expedition group = m_expeditions.get(_nest);
        if (group == null || group.state() != Expedition.State.WON || !group.startSideMission(m_clock.instant()))
        {
            return false;
        }
        forbidRevival(group);
        m_messages.tell(group, NestMessage.EXPEDITION_SIDE_MISSION);
        return true;
    }

    /**
     * Bring a member back to the entrance, because they ask for it.
     *
     * @param _player the player
     * @return why it is refused, or empty if the player is not in a group any more
     */
    public Optional<Refusal> leave(Player _player)
    {
        Optional<Expedition> group = of(_player.getUniqueId());
        if (group.filter(current -> !current.canLeave()).isPresent())
        {
            return Optional.of(Refusal.Reason.MUST_STAY);
        }
        bringBack(_player);
        return Optional.empty();
    }

    /**
     * Bring a member back to the entrance, whatever the difficulty.
     *
     * @param _player the player
     * @return false if the player is in no group
     */
    public boolean bringBack(Player _player)
    {
        Optional<Expedition> group = remove(_player);
        group.ifPresent(left -> m_exits.leave(_player, left.nest().entrance()));
        return group.isPresent();
    }

    /**
     * Remove a member who is no longer there, for example a dead one, without any teleport. The nest is put back when nobody is
     * left.
     *
     * @param _player the player
     * @return the group that the player left, or empty if there was none
     */
    public Optional<Expedition> remove(Player _player)
    {
        Optional<Expedition> found = of(_player.getUniqueId());
        found.ifPresent(group ->
        {
            boolean wasLeader = group.isLedBy(_player.getUniqueId());
            group.remove(_player.getUniqueId());
            m_revivals.allow(_player);
            m_messages.tell(group, NestMessage.GROUP_LEFT, _player);
            Optional<Player> leader = group.leader().map(Bukkit::getPlayer);
            if (group.members().isEmpty())
            {
                end(group);
            }
            else if (wasLeader && leader.isPresent())
            {
                m_messages.tell(group, NestMessage.GROUP_LEADER, leader.get());
            }
        });
        return found;
    }

    /**
     * Bring the group of a nest back to the entrance and put the nest back.
     *
     * @param _nest the identifier of the nest
     * @return false if the nest is free
     */
    public boolean close(String _nest)
    {
        Expedition group = m_expeditions.get(_nest);
        if (group == null)
        {
            return false;
        }
        close(group, NestMessage.CLOSED_BY_STAFF);
        return true;
    }

    /**
     * Stop the waves of a nest and put its rooms back, without touching the group.
     *
     * @param _nest the nest
     */
    public void reset(Nest _nest)
    {
        m_waves.stopAll(_nest.id());
        m_world.reset(_nest);
    }

    /**
     * Bring every group back to the entrance, when the server stops.
     */
    public void closeAll()
    {
        List.copyOf(m_expeditions.keySet()).forEach(this::close);
    }

    /**
     * Announce the time left, close the groups that stayed too long and erase what the finished groups left on the ground. Call
     * it each second.
     */
    public void tick()
    {
        if (m_hasLeftovers)
        {
            m_hasLeftovers = false;
            m_world.removeItemsAwayFrom(m_expeditions.values().stream().flatMap(group -> online(group).stream()).toList());
        }
        Instant now = m_clock.instant();
        for (Expedition group : List.copyOf(m_expeditions.values()))
        {
            if (group.isTimeOver(now))
            {
                close(group, switch (group.state())
                {
                    case HALL -> NestMessage.CLOSED_HALL;
                    case WON -> NestMessage.CLOSED_CHESTS;
                    default -> NestMessage.CLOSED_TOO_LONG;
                });
            }
            else
            {
                group.minutesToAnnounce(now).ifPresent(minutes ->
                        m_messages.tellMinutes(group, NestMessage.GROUP_MINUTES_LEFT, minutes));
            }
        }
    }

    private void add(Player _player, Expedition _group)
    {
        _group.add(_player.getUniqueId());
        m_messages.tell(_group, NestMessage.GROUP_JOINED, _player);
    }

    private void close(Expedition _group, NestMessage _reason)
    {
        m_messages.tell(_group, _reason);
        List<Player> members = online(_group);
        end(_group);
        for (Player member : members)
        {
            m_revivals.allow(member);
            m_exits.leave(member, _group.nest().entrance());
        }
    }

    private void end(Expedition _group)
    {
        m_expeditions.remove(_group.nest().id());
        if (_group.isLost())
        {
            m_events.publish(new ExpeditionLostEvent(_group.nest(), _group.difficulty().orElseThrow(), _group.participants(),
                    _group.duration(m_clock.instant())));
        }
        _group.close();
        m_hasLeftovers = true;
        reset(_group.nest());
    }

    private void forbidRevival(Expedition _group)
    {
        if (!_group.difficulty().orElseThrow().isForgiving())
        {
            online(_group).forEach(m_revivals::forbid);
        }
    }

    private static List<Player> online(Expedition _group)
    {
        return _group.members().stream().map(Bukkit::getPlayer).filter(player -> player != null).toList();
    }
}
