package fr.byxis.fireland.nest.entry;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.expedition.TestExpeditions;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InvitationsTest
{
    private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");
    private static final UUID GUEST = UUID.randomUUID();

    private final Expedition m_group = TestExpeditions.inTheHall("crypte", NOW);
    private final Invitations m_invitations = new Invitations();

    @Test
    void anInvitationIsForOnePlayerAndOneGroup()
    {
        m_invitations.send(GUEST, m_group, NOW);

        assertFalse(m_invitations.isValid(UUID.randomUUID(), m_group, NOW));
        assertFalse(m_invitations.isValid(GUEST, TestExpeditions.inTheHall("crypte", NOW), NOW));
        assertTrue(m_invitations.isValid(GUEST, m_group, NOW));
    }

    @Test
    void anInvitationWorksOnce()
    {
        m_invitations.send(GUEST, m_group, NOW);
        m_invitations.use(GUEST, m_group);

        assertFalse(m_invitations.isValid(GUEST, m_group, NOW));
    }

    @Test
    void anInvitationEndsAfterTwoMinutes()
    {
        m_invitations.send(GUEST, m_group, NOW);

        assertFalse(m_invitations.isValid(GUEST, m_group, NOW.plus(Duration.ofMinutes(2))));
    }

    @Test
    void aPlayerIsNotInvitedTwiceAtTheSameTime()
    {
        assertTrue(m_invitations.send(GUEST, m_group, NOW));
        assertFalse(m_invitations.send(GUEST, m_group, NOW.plusSeconds(119)));
        assertTrue(m_invitations.send(GUEST, m_group, NOW.plusSeconds(120)));
    }
}
