package fr.byxis.fireland.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FactionTest
{
    private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");

    private final UUID m_leader = UUID.randomUUID();
    private final UUID m_member = UUID.randomUUID();
    private final Faction m_faction = Faction.found(1, "Loups", m_leader, NOW);

    @Test
    void aNewFactionHasOnlyItsLeader()
    {
        assertEquals(m_leader, m_faction.leader());
        assertEquals(Set.of(m_leader), m_faction.members().keySet());
        assertEquals(0, m_faction.money());
    }

    @Test
    void theOldLeaderBecomesAModerator()
    {
        Faction faction = m_faction.withMember(m_member, new Member(Role.MEMBER, NOW)).withLeader(m_member);

        assertEquals(m_member, faction.leader());
        assertEquals(Role.MODERATOR, faction.roleOf(m_leader).orElseThrow());
    }

    @Test
    void aFactionCannotLoseItsLeader()
    {
        assertThrows(IllegalArgumentException.class, () -> m_faction.withoutMember(m_leader));
        assertThrows(IllegalArgumentException.class,
                () -> m_faction.withMember(m_member, new Member(Role.LEADER, NOW)));
        Map<UUID, Member> nobody = Map.of();
        assertThrows(IllegalArgumentException.class,
                () -> new Faction(1, "Loups", FactionColor.GRAY, 0, 0, true, NOW, nobody, Set.of()));
    }
}
