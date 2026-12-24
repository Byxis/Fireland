package fr.byxis.fireland.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InvitationsTest
{
    private final UUID m_player = UUID.randomUUID();
    private final Clock m_clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);

    @Test
    void severalInvitationsAreValidTogether()
    {
        Invitations invitations = new Invitations(Duration.ofMinutes(20), m_clock);
        invitations.add(m_player, 1);
        invitations.add(m_player, 2);

        assertEquals(Set.of(1, 2), invitations.of(m_player));
        invitations.clearFaction(1);
        assertEquals(Set.of(2), invitations.of(m_player));
        invitations.clear(m_player);
        assertEquals(Set.of(), invitations.of(m_player));
    }

    @Test
    void anInvitationEnds()
    {
        Invitations invitations = new Invitations(Duration.ZERO, m_clock);
        invitations.add(m_player, 1);

        assertEquals(Set.of(), invitations.of(m_player));
    }
}
