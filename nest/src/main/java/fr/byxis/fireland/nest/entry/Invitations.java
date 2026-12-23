package fr.byxis.fireland.nest.entry;

import fr.byxis.fireland.nest.expedition.Expedition;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Who may join which group, and until when. An invitation is for one player and works once.
 */
public class Invitations
{
    private static final Duration LIFE = Duration.ofMinutes(2);

    private final Map<Invitation, Instant> m_ends = new HashMap<>();

    /**
     * Invite a player.
     *
     * @param _guest the player
     * @param _group the group
     * @param _now   the current date
     * @return false if the player already has an invitation of this group
     */
    public boolean send(UUID _guest, Expedition _group, Instant _now)
    {
        m_ends.values().removeIf(end -> !end.isAfter(_now));
        return m_ends.putIfAbsent(new Invitation(_guest, _group), _now.plus(LIFE)) == null;
    }

    /**
     * Tell if a player can still answer.
     *
     * @param _guest the player who answers
     * @param _group the group
     * @param _now   the current date
     * @return false if the player was not invited, or if the invitation is old or used
     */
    public boolean isValid(UUID _guest, Expedition _group, Instant _now)
    {
        Instant end = m_ends.get(new Invitation(_guest, _group));
        return end != null && end.isAfter(_now);
    }

    /**
     * Use an invitation, when the player arrives.
     *
     * @param _guest the player
     * @param _group the group
     */
    public void use(UUID _guest, Expedition _group)
    {
        m_ends.remove(new Invitation(_guest, _group));
    }

    private record Invitation(UUID guest, Expedition group)
    {
    }
}
