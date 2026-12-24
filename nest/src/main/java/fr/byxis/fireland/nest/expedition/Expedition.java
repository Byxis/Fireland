package fr.byxis.fireland.nest.expedition;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.file.NestSettings;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;

/**
 * One group in one nest, from the hall to the way out. It keeps its nest as it was on arrival, so a change of the file never
 * touches a group that is inside. Only {@link ExpeditionService} changes it.
 */
public class Expedition
{
    private static final Set<Long> ANNOUNCED_MINUTES = Set.of(10L, 5L, 1L);
    private static final int SECONDS_PER_MINUTE = 60;

    private final Nest m_nest;
    private final NestSettings m_settings;
    private final Set<UUID> m_members = new LinkedHashSet<>();
    private final Set<UUID> m_participants = new LinkedHashSet<>();
    private final Set<UUID> m_guests = new HashSet<>();
    private State m_state = State.HALL;
    private Difficulty m_difficulty;
    private Instant m_start;
    private Instant m_limit;
    private long m_lastMinute;
    private boolean m_isRewarded;

    Expedition(Nest _nest, UUID _leader, NestSettings _settings, Instant _now)
    {
        this.m_nest = _nest;
        this.m_settings = _settings;
        m_members.add(_leader);
        limit(_now.plus(_settings.hallLimit()), _now);
    }

    /**
     * Get the nest, as its file was when the group arrived.
     *
     * @return the nest
     */
    public Nest nest()
    {
        return m_nest;
    }

    /**
     * Get the members who are still inside.
     *
     * @return a copy, from the oldest member to the newest
     */
    public List<UUID> members()
    {
        return List.copyOf(m_members);
    }

    /**
     * Get the leader, who is the oldest member.
     *
     * @return the leader, or empty if nobody is left
     */
    public Optional<UUID> leader()
    {
        return m_members.stream().findFirst();
    }

    /**
     * Tell if a player is the leader.
     *
     * @param _player the player
     * @return whether the player decides for the group
     */
    public boolean isLedBy(UUID _player)
    {
        return leader().filter(_player::equals).isPresent();
    }

    /**
     * Get the state.
     *
     * @return the state
     */
    public State state()
    {
        return m_state;
    }

    /**
     * Get the chosen difficulty.
     *
     * @return the difficulty, or empty in the hall
     */
    public Optional<Difficulty> difficulty()
    {
        return Optional.ofNullable(m_difficulty);
    }

    /**
     * Tell if the group has no place left.
     *
     * @return whether the group is full
     */
    public boolean isFull()
    {
        return m_members.size() >= m_settings.largestGroup();
    }

    /**
     * Tell if a player is invited and has not come yet.
     *
     * @param _player the player
     * @return whether the group waits for the player
     */
    public boolean isInvited(UUID _player)
    {
        return m_guests.contains(_player);
    }

    /**
     * Tell if the group is fighting, side mission included.
     *
     * @return false in the hall and while the group opens the chests
     */
    public boolean isInProgress()
    {
        return m_state == State.IN_PROGRESS || m_state == State.SIDE_MISSION;
    }

    /**
     * Tell if a dead member keeps the inventory, until the way out.
     *
     * @return true in the forgiving difficulty, once the expedition has started
     */
    public boolean keepsInventory()
    {
        return m_difficulty != null && m_difficulty.isForgiving();
    }

    /**
     * Tell if a member can leave.
     *
     * @return false during a difficulty that forgives nothing
     */
    public boolean canLeave()
    {
        return !isInProgress() || m_difficulty.isForgiving();
    }

    /**
     * Get everybody who took part in the expedition, even those who left it.
     *
     * @return the players, or nobody in the hall
     */
    Set<UUID> participants()
    {
        return Set.copyOf(m_participants);
    }

    Duration duration(Instant _now)
    {
        return Duration.between(m_start, _now);
    }

    boolean invite(UUID _player)
    {
        return m_guests.add(_player);
    }

    void add(UUID _player)
    {
        m_guests.remove(_player);
        m_members.add(_player);
        if (m_start != null)
        {
            m_participants.add(_player);
        }
    }

    boolean remove(UUID _player)
    {
        return m_members.remove(_player);
    }

    void start(Difficulty _difficulty, Instant _now)
    {
        require(m_state == State.HALL);
        m_state = State.IN_PROGRESS;
        m_difficulty = _difficulty;
        m_start = _now;
        m_participants.addAll(m_members);
        limit(_now.plus(m_settings.expeditionLimit()), _now);
    }

    /**
     * End the fight.
     *
     * @param _now the current date
     * @return whether it is the first time, which gives the rewards
     */
    boolean win(Instant _now)
    {
        require(isInProgress());
        boolean isFirst = !m_isRewarded;
        m_state = State.WON;
        m_isRewarded = true;
        limit(_now.plus(m_settings.chestsLimit()), _now);
        return isFirst;
    }

    /**
     * Start a side mission, which stops the countdown of the way out. The limit of the expedition still counts from its start.
     *
     * @param _now the current date
     * @return false if the expedition has already lasted too long
     */
    boolean startSideMission(Instant _now)
    {
        require(m_state == State.WON);
        Instant limit = m_start.plus(m_settings.expeditionLimit());
        if (!limit.isAfter(_now))
        {
            return false;
        }
        m_state = State.SIDE_MISSION;
        limit(limit, _now);
        return true;
    }

    void close()
    {
        m_state = State.CLOSED;
        m_members.clear();
    }

    boolean isLost()
    {
        return m_start != null && !m_isRewarded;
    }

    boolean isTimeOver(Instant _now)
    {
        return !m_limit.isAfter(_now);
    }

    /**
     * Get the minutes to announce now: every one while the group opens the chests, and only the last ones before.
     *
     * @param _now the current date
     * @return the minutes left, or empty if there is nothing to say
     */
    OptionalLong minutesToAnnounce(Instant _now)
    {
        long minutes = minutesLeft(_now);
        if (minutes == m_lastMinute)
        {
            return OptionalLong.empty();
        }
        m_lastMinute = minutes;
        boolean isAnnounced = m_state == State.WON || ANNOUNCED_MINUTES.contains(minutes);
        return isAnnounced ? OptionalLong.of(minutes) : OptionalLong.empty();
    }

    private void limit(Instant _limit, Instant _now)
    {
        m_limit = _limit;
        m_lastMinute = minutesLeft(_now);
    }

    private long minutesLeft(Instant _now)
    {
        return Math.ceilDiv(Duration.between(_now, m_limit).toSeconds(), SECONDS_PER_MINUTE);
    }

    private void require(boolean _isPossible)
    {
        if (!_isPossible)
        {
            throw new IllegalStateException("Not possible for a group in the state " + m_state);
        }
    }

    /** Where a group is in its expedition. */
    public enum State implements MessageKey
    {
        /** The leader chooses the members and the difficulty. */
        HALL("hall"),
        /** The group fights. */
        IN_PROGRESS("in-progress"),
        /** The group succeeded and opens the chests. */
        WON("won"),
        /** The group fights again after its success. */
        SIDE_MISSION("side-mission"),
        /** Everybody left. */
        CLOSED("closed");

        private final String m_path;

        State(String _path)
        {
            this.m_path = "nest.state." + _path;
        }

        @Override
        public String path()
        {
            return m_path;
        }
    }
}
