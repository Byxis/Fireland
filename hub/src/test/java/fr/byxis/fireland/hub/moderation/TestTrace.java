package fr.byxis.fireland.hub.moderation;

import fr.byxis.fireland.analytics.fact.Fact;
import fr.byxis.fireland.analytics.fact.FactRecorder;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * A trace in memory, for the tests. This class contains no test.
 */
public class TestTrace
{
    private final List<Fact> m_facts = new ArrayList<>();
    private final FactRecorder m_recorder = new FactRecorder(m_facts::addAll, 100, Logger.getLogger("test"));
    private final Set<Player> m_fighters = new HashSet<>();
    private final StaffTrace m_trace;
    private Instant m_now = Instant.EPOCH;

    /**
     * Create the trace, where a diamond is the item GEM of Fireland.
     */
    public TestTrace()
    {
        this.m_trace = new StaffTrace(new PlayerFacts(m_recorder, Clock.systemUTC(), "6.0"), m_fighters::contains,
                item -> item.getType() == Material.DIAMOND ? Optional.of("GEM") : Optional.empty(), () -> m_now);
    }

    /**
     * Get the trace to test.
     *
     * @return the trace
     */
    public StaffTrace get()
    {
        return m_trace;
    }

    /**
     * Read what was recorded.
     *
     * @return the type, the subject and the amount of each fact, separated by spaces and without the missing ones
     */
    public List<String> read()
    {
        m_recorder.flush();
        return m_facts.stream().map(fact -> fact.type() + (fact.subject() == null ? "" : " " + fact.subject())
                + (fact.amount() == null ? "" : " " + fact.amount())).toList();
    }

    /**
     * Let the time go on.
     *
     * @param _time how long
     */
    void wait(Duration _time)
    {
        m_now = m_now.plus(_time);
    }

    /**
     * Put a player in combat.
     *
     * @param _player the player
     */
    void fight(Player _player)
    {
        m_fighters.add(_player);
    }
}
