package fr.byxis.fireland.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.faction.event.FactionCreatedEvent;
import fr.byxis.fireland.faction.event.FactionDisbandedEvent;
import fr.byxis.fireland.faction.event.MemberJoinedEvent;
import fr.byxis.fireland.faction.event.MemberLeftEvent;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class MembershipsTest
{
    private static final Optional<Refusal> DONE = Optional.empty();

    @TempDir
    private Path m_folder;

    private FactionServer m_server;
    private Memberships m_memberships;
    private PlayerMock m_leader;
    private PlayerMock m_moderator;
    private PlayerMock m_member;
    private PlayerMock m_stranger;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new FactionServer(m_folder);
        m_memberships = m_server.memberships();
        m_leader = m_server.join("Leader");
        m_moderator = m_server.join("Moderator");
        m_member = m_server.join("Member");
        m_stranger = m_server.join("Stranger");
        m_server.found(m_leader, "Loups", m_moderator, m_member);
        m_memberships.changeRole(m_leader, m_moderator.getUniqueId(), Role.MODERATOR);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void thePlayerPaysTheCreationAndLeads()
    {
        m_server.economy().wallet().set(m_stranger, "1500");

        assertEquals(DONE, m_memberships.create(m_stranger, "Ours"));
        assertEquals("500", m_server.economy().wallet().balance(m_stranger).toPlainString());
        assertEquals(m_stranger.getUniqueId(), m_server.factionOf(m_stranger).leader());
        assertEquals("Ours", m_server.events(FactionCreatedEvent.class).getLast().getFaction().name());
    }

    @Test
    void aRefusedCreationIsNotPaid()
    {
        assertEquals(Optional.of(Refusal.NAME_TAKEN), m_memberships.create(m_stranger, "LÔUPS"));
        assertEquals(Optional.of(Refusal.NAME_INVALID), m_memberships.create(m_stranger, "a b"));
        assertEquals(Optional.of(Refusal.HAS_FACTION), m_memberships.create(m_member, "Ours"));
        m_server.setLevel(m_stranger, 9);
        assertEquals(Optional.of(Refusal.LEVEL_TOO_LOW), m_memberships.create(m_stranger, "Ours"));
        m_server.setLevel(m_stranger, 10);
        assertEquals("1000000", m_server.economy().wallet().balance(m_stranger).toPlainString());

        m_server.economy().wallet().set(m_stranger, "999.99");
        assertEquals(Optional.of(Refusal.POCKET_EMPTY), m_memberships.create(m_stranger, "Ours"));
        assertTrue(m_server.factions().findByName("Ours").isEmpty());
    }

    @Test
    void onlyAModeratorInvites()
    {
        m_server.set(m_leader, 1, 0);

        assertEquals(Optional.of(Refusal.NOT_ALLOWED), m_memberships.invite(m_member, m_stranger));
        assertEquals(Optional.of(Refusal.NO_FACTION), m_memberships.invite(m_stranger, m_member));
        assertEquals(DONE, m_memberships.invite(m_moderator, m_stranger));
        assertEquals(DONE, m_memberships.join(m_stranger, m_server.factionOf(m_leader)));
        assertEquals(Role.MEMBER, m_server.factionOf(m_leader).roleOf(m_stranger.getUniqueId()).orElseThrow());
        assertEquals(m_stranger.getUniqueId(), m_server.events(MemberJoinedEvent.class).getLast().getPlayerId());
    }

    @Test
    void anInvitationIsRefusedToTheOnesWhoCannotJoin()
    {
        assertEquals(Optional.of(Refusal.TARGET_HAS_FACTION), m_memberships.invite(m_leader, m_member));
        assertEquals(Optional.of(Refusal.FACTION_FULL), m_memberships.invite(m_leader, m_stranger));
    }

    @Test
    void theRulesAreCheckedAgainWhenJoining()
    {
        m_server.set(m_leader, 1, 0);
        m_memberships.invite(m_leader, m_stranger);
        m_server.set(m_leader, 0, 0);

        assertEquals(Optional.of(Refusal.FACTION_FULL), m_memberships.join(m_stranger, m_server.factionOf(m_leader)));
        m_server.set(m_leader, 1, 0);
        m_server.setLevel(m_stranger, 9);
        assertEquals(Optional.of(Refusal.LEVEL_TOO_LOW), m_memberships.join(m_stranger, m_server.factionOf(m_leader)));
    }

    @Test
    void anInvitationLastsTwentyMinutes()
    {
        m_server.set(m_leader, 1, 0);
        m_memberships.invite(m_leader, m_stranger);
        m_server.wait(Duration.ofMinutes(20));

        assertEquals(Optional.of(Refusal.NOT_INVITED), m_memberships.join(m_stranger, m_server.factionOf(m_leader)));
    }

    @Test
    void joiningCancelsTheOtherInvitations()
    {
        PlayerMock other = m_server.join("Other");
        m_server.found(other, "Ours");
        m_server.set(m_leader, 1, 0);
        m_memberships.invite(m_leader, m_stranger);
        m_memberships.invite(other, m_stranger);
        assertEquals(2, m_memberships.invitationsOf(m_stranger.getUniqueId()).size());

        m_memberships.join(m_stranger, m_server.factionOf(other));
        m_memberships.leave(m_stranger);

        assertEquals(List.of(), m_memberships.invitationsOf(m_stranger.getUniqueId()));
    }

    @Test
    void anInvitationSurvivesANewName()
    {
        m_server.set(m_leader, 1, 3000);
        m_memberships.invite(m_leader, m_stranger);
        m_server.treasury().rename(m_leader, "Renards");

        Faction invited = m_memberships.invitationsOf(m_stranger.getUniqueId()).getFirst();
        assertEquals("Renards", invited.name());
        assertEquals(DONE, m_memberships.join(m_stranger, invited));
    }

    @Test
    void aMemberLeavesButNotTheLeader()
    {
        assertEquals(DONE, m_memberships.leave(m_member));
        assertEquals(Optional.of(Refusal.LEADER_STAYS), m_memberships.leave(m_leader));

        MemberLeftEvent event = m_server.events(MemberLeftEvent.class).getLast();
        assertEquals(m_member.getUniqueId(), event.getPlayerId());
        assertEquals(MemberLeftEvent.Reason.LEFT, event.getReason());
        assertTrue(m_server.factions().factionOf(m_member.getUniqueId()).isEmpty());
    }

    @Test
    void aModeratorKicksOnlyTheMembers()
    {
        assertEquals(Optional.of(Refusal.CANNOT_KICK), m_memberships.kick(m_moderator, m_leader.getUniqueId()));
        assertEquals(Optional.of(Refusal.NOT_A_MEMBER), m_memberships.kick(m_moderator, m_stranger.getUniqueId()));
        assertEquals(Optional.of(Refusal.NOT_ALLOWED), m_memberships.kick(m_member, m_moderator.getUniqueId()));
        assertEquals(DONE, m_memberships.kick(m_moderator, m_member.getUniqueId()));
        assertEquals(DONE, m_memberships.kick(m_leader, m_moderator.getUniqueId()));
        assertEquals(MemberLeftEvent.Reason.KICKED, m_server.events(MemberLeftEvent.class).getLast().getReason());
    }

    @Test
    void onlyThePlayerWhoWasAwayIsToldLater()
    {
        m_member.disconnect();
        m_memberships.kick(m_leader, m_member.getUniqueId());
        m_memberships.kick(m_leader, m_moderator.getUniqueId());

        Factions factions = m_server.factions();
        assertEquals("Loups", factions.takeUnreadDepartures(m_member.getUniqueId()).getFirst().name());
        assertEquals(List.of(), factions.takeUnreadDepartures(m_member.getUniqueId()));
        assertEquals(List.of(), factions.takeUnreadDepartures(m_moderator.getUniqueId()));
    }

    @Test
    void theLeaderChangesTheRoles()
    {
        UUID member = m_member.getUniqueId();

        assertEquals(DONE, m_memberships.changeRole(m_leader, member, Role.MODERATOR));
        assertEquals(Optional.of(Refusal.ROLE_UNCHANGED), m_memberships.changeRole(m_leader, member, Role.MODERATOR));
        assertEquals(DONE, m_memberships.changeRole(m_leader, member, Role.MEMBER));
        assertEquals(Optional.of(Refusal.NOT_ALLOWED), m_memberships.changeRole(m_moderator, member, Role.MODERATOR));
        assertEquals(Optional.of(Refusal.NOT_A_MEMBER),
                m_memberships.changeRole(m_leader, m_stranger.getUniqueId(), Role.MODERATOR));
        assertEquals(Optional.of(Refusal.ROLE_UNCHANGED),
                m_memberships.changeRole(m_leader, m_leader.getUniqueId(), Role.MEMBER));
    }

    @Test
    void theNewLeaderCanDoEverything()
    {
        assertEquals(DONE, m_memberships.giveLeadership(m_leader, m_member.getUniqueId()));

        assertEquals(Role.MODERATOR, m_server.factionOf(m_leader).roleOf(m_leader.getUniqueId()).orElseThrow());
        assertEquals(Optional.of(Refusal.NOT_ALLOWED), m_memberships.disband(m_leader));
        assertEquals(DONE, m_memberships.disband(m_member));
    }

    @Test
    void theEndOfAFactionFreesItsPlayers()
    {
        assertEquals(DONE, m_memberships.disband(m_leader));

        assertEquals(1, m_server.events(FactionDisbandedEvent.class).size());
        assertEquals(Set.of(m_leader.getUniqueId(), m_moderator.getUniqueId(), m_member.getUniqueId()),
                Set.copyOf(m_server.events(MemberLeftEvent.class).stream().map(MemberLeftEvent::getPlayerId).toList()));
        assertEquals(Set.of(), m_server.factions().membersOf(m_member.getUniqueId()));
        assertEquals(DONE, m_memberships.create(m_member, "Loups"));
    }

    @Test
    void theStaffHelpsAFactionWithoutItsLeader()
    {
        assertEquals(Optional.of(Refusal.LEADER_STAYS), m_memberships.kick(m_leader.getUniqueId()));
        assertEquals(DONE, m_memberships.appoint(m_member.getUniqueId()));
        assertEquals(DONE, m_memberships.kick(m_leader.getUniqueId()));
        assertEquals(Optional.of(Refusal.NOT_A_MEMBER), m_memberships.appoint(m_stranger.getUniqueId()));
        assertEquals(Optional.of(Refusal.TARGET_HAS_FACTION),
                m_memberships.add(m_member.getUniqueId(), m_server.factionOf(m_member)));
    }

    @Test
    void theStaffDemotesAModeratorButNeverTheLeader()
    {
        assertEquals(Optional.of(Refusal.LEADER_STAYS), m_memberships.demote(m_leader.getUniqueId()));
        assertEquals(DONE, m_memberships.demote(m_moderator.getUniqueId()));
        assertEquals(Optional.of(Role.MEMBER),
                m_server.factionOf(m_leader).roleOf(m_moderator.getUniqueId()));
        assertEquals(Optional.of(Refusal.ROLE_UNCHANGED), m_memberships.demote(m_moderator.getUniqueId()));
        assertEquals(Optional.of(Refusal.NOT_A_MEMBER), m_memberships.demote(m_stranger.getUniqueId()));
    }
}
