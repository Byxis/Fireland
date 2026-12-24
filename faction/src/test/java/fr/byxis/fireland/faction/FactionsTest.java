package fr.byxis.fireland.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class FactionsTest
{
    @TempDir
    private Path m_folder;

    private FactionServer m_server;
    private Factions m_factions;
    private PlayerMock m_leader;
    private PlayerMock m_member;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new FactionServer(m_folder);
        m_factions = m_server.factions();
        m_leader = m_server.join("Leader");
        m_member = m_server.join("Member");
        m_server.found(m_leader, "Éclaireurs", m_member);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void aRestartGivesTheSameFactions()
    {
        m_server.set(m_leader, 5, 1234, Perk.NAMES, Perk.SKINS);
        m_factions.saveAll();

        Factions restarted = m_server.reload();
        assertEquals(m_server.factionOf(m_leader), restarted.factionOf(m_member.getUniqueId()).orElseThrow());
        assertEquals(Set.of(m_leader.getUniqueId(), m_member.getUniqueId()),
                restarted.membersOf(m_leader.getUniqueId()));
        assertEquals(0, m_factions.countUnsaved());
    }

    @Test
    void aNewNameKeepsTheRest()
    {
        m_server.set(m_leader, 1, 3000, Perk.NAMES);
        m_factions.saveAll();
        m_server.treasury().rename(m_leader, "Renards");
        m_factions.saveAll();

        Factions restarted = m_server.reload();
        assertTrue(restarted.findByName("Éclaireurs").isEmpty());
        assertEquals(m_server.factionOf(m_leader), restarted.findByName("Renards").orElseThrow());
        assertEquals(1, restarted.all().size());
    }

    @Test
    void aDisbandedFactionDisappears()
    {
        m_factions.saveAll();
        int id = m_server.factionOf(m_leader).id();
        m_server.memberships().disband(m_leader);
        m_factions.saveAll();

        Factions restarted = m_server.reload();
        assertEquals(List.of(), restarted.all());
        assertEquals(id + 1, restarted.nextNumber());
    }

    @Test
    void aPlayerWhoLeavesSavesOnlyTheirFaction()
    {
        PlayerMock other = m_server.join("Other");
        m_server.found(other, "Ours");

        m_factions.save(other.getUniqueId());

        assertEquals(List.of("Ours"), m_server.reload().all().stream().map(Faction::name).toList());
        m_factions.save(UUID.randomUUID());
        assertEquals(1, m_factions.countUnsaved());
    }

    @Test
    void aPlayerWhoChangedFactionIsSavedInTheNewOne()
    {
        PlayerMock other = m_server.join("Other");
        m_server.found(other, "Ours");
        m_factions.saveAll();
        m_server.memberships().leave(m_member);
        m_server.memberships().add(m_member.getUniqueId(), m_server.factionOf(other));

        m_factions.save(m_member.getUniqueId());

        Factions restarted = m_server.reload();
        assertEquals("Ours", restarted.factionOf(m_member.getUniqueId()).orElseThrow().name());
        assertEquals(Set.of(m_leader.getUniqueId()), restarted.membersOf(m_leader.getUniqueId()));
    }

    @Test
    void aSaveNeverLeavesAFactionWithoutLeader()
    {
        PlayerMock other = m_server.join("Other");
        m_factions.saveAll();
        m_server.memberships().disband(m_leader);
        m_server.found(m_leader, "Renards", other);

        m_factions.save(other.getUniqueId());

        assertEquals(List.of("Renards"), m_server.reload().all().stream().map(Faction::name).toList());
    }

    @Test
    void aSaveFollowsEveryMemberWhoComesFromAnotherFaction()
    {
        PlayerMock other = m_server.join("Other");
        PlayerMock last = m_server.join("Last");
        m_server.found(other, "Renards");
        m_factions.saveAll();
        m_server.memberships().disband(other);
        m_server.memberships().add(other.getUniqueId(), m_server.factionOf(m_leader));
        m_server.memberships().leave(m_member);
        m_server.found(m_member, "Lynx", last);

        m_factions.save(last.getUniqueId());

        Factions restarted = m_server.reload();
        assertEquals(Set.of("Éclaireurs", "Lynx"),
                restarted.all().stream().map(Faction::name).collect(Collectors.toSet()));
        assertEquals("Éclaireurs", restarted.factionOf(other.getUniqueId()).orElseThrow().name());
    }

    @Test
    void aFailedSaveIsTriedAgain() throws SQLException
    {
        m_server.economy().database().hide("faction_unlocks");
        m_factions.saveAll();
        assertEquals(1, m_factions.countUnsaved());

        m_server.economy().database().show("faction_unlocks");
        assertEquals(List.of(), m_server.reload().all());
        m_factions.saveAll();
        assertEquals(1, m_server.reload().all().size());
    }

    @Test
    void aPlayerWhoWasAwayIsToldAfterARestart()
    {
        m_member.disconnect();
        m_server.memberships().kick(m_leader, m_member.getUniqueId());
        m_factions.saveAll();

        Factions restarted = m_server.reload();
        assertEquals("Éclaireurs", restarted.takeUnreadDepartures(m_member.getUniqueId()).getFirst().name());
        restarted.saveAll();
        assertEquals(List.of(), m_server.reload().takeUnreadDepartures(m_member.getUniqueId()));
    }

    @Test
    void theNameIsFoundWithoutCapitalsAndAccents()
    {
        assertEquals(m_server.factionOf(m_leader), m_factions.findByName("ECLAIREURS").orElseThrow());
    }
}
