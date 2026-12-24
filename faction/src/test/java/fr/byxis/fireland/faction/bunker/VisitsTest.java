package fr.byxis.fireland.faction.bunker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.faction.Refusal;
import fr.byxis.fireland.faction.Role;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class VisitsTest
{
    private static final Optional<MessageKey> DONE = Optional.empty();

    @TempDir
    private Path m_folder;

    private BunkerServer m_server;
    private PlayerMock m_leader;
    private PlayerMock m_member;
    private PlayerMock m_visitor;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new BunkerServer(m_folder);
        m_leader = m_server.join("Anna");
        m_member = m_server.join("Ben");
        m_visitor = m_server.join("Carl");
        m_server.settle(m_leader, "Loups", m_member);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    private Visits visits()
    {
        return m_server.services().visits();
    }

    private static Optional<MessageKey> refused(MessageKey _reason)
    {
        return Optional.of(_reason);
    }

    private void reconnect(PlayerMock _player)
    {
        m_server.economy().get().getPluginManager().callEvent(new PlayerJoinEvent(_player, Component.empty()));
    }

    private void assertWentBack(PlayerMock _player)
    {
        assertFalse(m_server.isInBunkerWorld(_player));
        assertEquals(20, _player.getLocation().getZ());
        assertTrue(visits().visitOf(_player).isEmpty());
    }

    @Test
    void theFirstVisitCreatesTheBunker()
    {
        assertTrue(m_server.isInBunkerWorld(m_leader));
        assertEquals(1, m_server.bunkerOf(m_leader).level());
        assertEquals(DONE, visits().enter(m_member));
        assertEquals(List.of("default1@1"), m_server.built());
        assertEquals(2, visits().inside(m_server.bunkerOf(m_leader).faction()).size());
    }

    @Test
    void theGroundOfTheNextBunkerIsPreparedOnce()
    {
        visits().prepareNextSite();
        visits().enter(m_member);
        assertEquals(List.of(2), m_server.prepared());

        m_server.settle(m_server.join("Dora"), "Renards");

        assertEquals(List.of(2, 3), m_server.prepared());
    }

    @Test
    void leavingBringsThePlayerBack()
    {
        assertEquals(DONE, visits().leave(m_leader));

        assertWentBack(m_leader);
        assertEquals(refused(BunkerRefusal.NOT_INSIDE), visits().leave(m_leader));
    }

    @Test
    void theEntryIsRefusedWithItsReason()
    {
        assertEquals(refused(Refusal.NO_FACTION), visits().enter(m_visitor));
        m_server.endanger(m_leader);
        assertEquals(refused(BunkerRefusal.ALREADY_INSIDE), visits().enter(m_leader));
        m_server.fight(m_member);
        assertEquals(refused(BunkerRefusal.IN_COMBAT), visits().enter(m_member));
        m_server.endanger(m_member);
        assertEquals(refused(BunkerRefusal.NOT_SAFE), visits().enter(m_member));
        m_server.factions().set(m_leader, 4, 0);
        assertEquals(refused(BunkerRefusal.FACTION_LEVEL_TOO_LOW), visits().enter(m_member));
    }

    @Test
    void aBunkerThatCannotBeBuiltKeepsThePlayerOutside()
    {
        m_server.restart();
        m_server.breakSchematics();

        assertEquals(refused(BunkerRefusal.UNAVAILABLE), visits().enter(m_member));
        assertWentBack(m_member);
    }

    @Test
    void aVisitorNeedsAnInvitation()
    {
        assertEquals(refused(BunkerRefusal.NOT_INVITED),
                visits().join(m_visitor, m_server.factions().factionOf(m_leader)));
        assertEquals(DONE, visits().invite(m_leader, m_visitor));
        assertEquals(List.of(m_server.factions().factionOf(m_leader)), visits().invitationsOf(m_visitor));
        assertEquals(DONE, visits().join(m_visitor, m_server.factions().factionOf(m_leader)));

        assertEquals(DONE, visits().leave(m_visitor));
        assertEquals(DONE, visits().join(m_visitor, m_server.factions().factionOf(m_leader)));
    }

    @Test
    void onlyAModeratorInsideInvites()
    {
        assertEquals(refused(BunkerRefusal.NOT_INSIDE), visits().invite(m_member, m_visitor));
        visits().enter(m_member);
        assertEquals(refused(Refusal.NOT_ALLOWED), visits().invite(m_member, m_visitor));
        m_server.factions().memberships().changeRole(m_leader, m_member.getUniqueId(), Role.MODERATOR);
        assertEquals(DONE, visits().invite(m_member, m_visitor));
        assertEquals(refused(BunkerRefusal.TARGET_IS_MEMBER), visits().invite(m_member, m_leader));
    }

    @Test
    void theVisitorsLeaveWithTheirHost()
    {
        visits().invite(m_leader, m_visitor);
        visits().join(m_visitor, m_server.factions().factionOf(m_leader));
        visits().enter(m_member);

        visits().leave(m_leader);

        assertWentBack(m_visitor);
        assertTrue(visits().visitOf(m_member).isPresent());
        assertEquals(refused(BunkerRefusal.NOT_INVITED),
                visits().join(m_visitor, m_server.factions().factionOf(m_leader)));
    }

    @Test
    void aVisitorWhoJoinedTheFactionStays()
    {
        visits().invite(m_leader, m_visitor);
        visits().join(m_visitor, m_server.factions().factionOf(m_leader));
        m_server.factions().memberships().add(m_visitor.getUniqueId(), m_server.factions().factionOf(m_leader));

        visits().leave(m_leader);

        assertTrue(visits().visitOf(m_visitor).isPresent());
    }

    @Test
    void theInvitationsNameTheirBunker()
    {
        PlayerMock other = m_server.join("Dora");
        m_server.settle(other, "Renards");
        visits().invite(m_leader, m_visitor);
        visits().invite(other, m_visitor);

        visits().join(m_visitor, m_server.factions().factionOf(other));

        assertEquals(m_server.bunkerOf(other).faction(), visits().visitOf(m_visitor).orElseThrow().faction());
        assertEquals(2, m_server.bunkerOf(other).place());
    }

    @Test
    void theStaffEntersWithoutInvitation()
    {
        m_server.economy().allow(m_visitor, BunkerPermission.MANAGE);
        m_server.endanger(m_visitor);

        assertEquals(DONE, visits().join(m_visitor, m_server.factions().factionOf(m_leader)));
    }

    @Test
    void theStaffDoesNotCreateABunker()
    {
        m_server.economy().allow(m_visitor, BunkerPermission.MANAGE);
        PlayerMock other = m_server.join("Dora");
        m_server.factions().found(other, "Renards");

        assertEquals(refused(BunkerRefusal.NO_BUNKER),
                visits().join(m_visitor, m_server.factions().factionOf(other)));
    }

    @Test
    void aMemberWhoIsKickedGoesBack()
    {
        visits().enter(m_member);
        m_server.factions().memberships().kick(m_leader, m_member.getUniqueId());
        m_server.replay();

        assertWentBack(m_member);
    }

    @Test
    void aPlayerWhoDisconnectsInsideGoesBackLater()
    {
        visits().invite(m_leader, m_visitor);
        visits().join(m_visitor, m_server.factions().factionOf(m_leader));

        visits().disconnect(m_leader);
        assertWentBack(m_visitor);
        assertTrue(m_server.isInBunkerWorld(m_leader));

        m_server.services().saver().saveAll();
        m_server.restart();
        reconnect(m_leader);
        assertWentBack(m_leader);

        m_server.services().saver().saveAll();
        m_server.restart();
        m_leader.teleport(new Location(m_server.economy().get().getWorld("bunker"), 0, 64, 0));
        reconnect(m_leader);
        assertTrue(m_server.isInBunkerWorld(m_leader));
    }

    @Test
    void aWorldThatNoLongerExistsIsReplacedByTheSpawn()
    {
        WorldMock event = m_server.economy().get().addSimpleWorld("event");
        m_member.teleport(new Location(event, 5, 64, 5));
        visits().enter(m_member);
        m_server.economy().get().removeWorld(event);

        visits().leave(m_member);

        assertEquals(m_server.economy().get().getWorlds().getFirst().getSpawnLocation().toBlockLocation(),
                m_member.getLocation().toBlockLocation());
    }

    @Test
    void leavingTheWorldAnotherWayEndsTheVisit()
    {
        Location elsewhere = new Location(m_server.economy().get().getWorld("world"), 99, 64, 99);
        Location before = m_leader.getLocation();
        m_leader.teleport(elsewhere);
        m_server.economy().get().getPluginManager()
                .callEvent(new PlayerChangedWorldEvent(m_leader, before.getWorld()));

        assertEquals(99, m_leader.getLocation().getZ());
        assertTrue(visits().visitOf(m_leader).isEmpty());
    }

    @Test
    void theEndOfAFactionErasesItsBunker()
    {
        visits().enter(m_member);
        PlayerMock other = m_server.join("Dora");
        m_server.factions().memberships().disband(m_leader);
        m_server.replay();

        assertWentBack(m_leader);
        assertWentBack(m_member);
        assertEquals("erased@1", m_server.built().getLast());
        m_server.settle(other, "Renards");
        assertEquals(1, m_server.bunkerOf(other).place());
    }
}
