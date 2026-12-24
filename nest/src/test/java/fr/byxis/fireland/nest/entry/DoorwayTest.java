package fr.byxis.fireland.nest.entry;

import static fr.byxis.fireland.economy.EconomyServer.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.nest.NestServer;
import fr.byxis.fireland.nest.TestNests;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.EntryCondition;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.expedition.Expedition;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class DoorwayTest
{
    private static final Nest CRYPT = TestNests.nest("crypte");
    private static final int ARRIVAL_TICKS = 201;

    private NestServer m_server;
    private Doorway m_doorway;
    private PlayerMock m_anna;
    private PlayerMock m_ben;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new NestServer();
        m_doorway = m_server.doorway();
        m_anna = m_server.join("Anna");
        m_ben = m_server.join("Ben");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void waitForArrival()
    {
        m_server.economy().get().getScheduler().performTicks(ARRIVAL_TICKS);
    }

    private boolean isInside(PlayerMock _player)
    {
        return _player.getWorld().equals(m_server.world())
                && m_server.expeditions().of(_player.getUniqueId()).isPresent();
    }

    private Expedition openWithAnna()
    {
        m_anna.teleport(new Location(m_server.world(), 0.5, 20, 0.5));
        Expedition group = m_server.open(CRYPT, m_anna);
        read(m_anna);
        return group;
    }

    private void assertRefused(PlayerMock _player, Nest _nest)
    {
        read(_player);
        m_doorway.enter(_player, _nest);
        assertEquals(List.of("nest.refused.message"), read(_player));
        waitForArrival();
        assertFalse(isInside(_player));
    }

    @Test
    void theFirstPlayerLeadsANewGroup()
    {
        m_doorway.enter(m_anna, CRYPT);
        assertFalse(isInside(m_anna));

        waitForArrival();

        assertTrue(isInside(m_anna));
        assertTrue(m_server.expeditions().in("crypte").orElseThrow().isLedBy(m_anna.getUniqueId()));
    }

    @Test
    void onlyOneOfTwoLeadersArrives()
    {
        m_doorway.enter(m_anna, CRYPT);
        m_doorway.enter(m_ben, CRYPT);

        waitForArrival();

        assertTrue(isInside(m_anna));
        assertFalse(isInside(m_ben));
        assertEquals(m_server.overworld(), m_ben.getWorld());
    }

    @Test
    void aPlayerInCombatOrWithoutPermissionStaysOutside()
    {
        assertRefused(m_anna, TestNests.nest("laboratoire"));
        m_server.fighters().add(m_anna);
        assertRefused(m_anna, CRYPT);
    }

    @Test
    void theRulesAreCheckedAgainOnArrival()
    {
        m_doorway.enter(m_anna, CRYPT);
        m_server.economy().get().getScheduler().performTicks(ARRIVAL_TICKS / 2);
        m_server.fighters().add(m_anna);

        waitForArrival();

        assertFalse(isInside(m_anna));
    }

    @Test
    void anItemIsRecognizedByItsIdentifierOrItsMaterial()
    {
        Nest needsKey = TestNests.nest("crypte", true, CRYPT.opening(), CRYPT.reward(),
                new EntryCondition.Item("latus_bunker_key", EntryCondition.Audience.LEADER),
                new EntryCondition.Item("DIAMOND_SWORD", EntryCondition.Audience.LEADER));
        m_anna.getInventory().addItem(new ItemStack(Material.SLIME_BALL), new ItemStack(Material.DIAMOND_SWORD));
        assertRefused(m_anna, needsKey);

        m_anna.getInventory().addItem(m_server.items().create("latus_bunker_key", 1).orElseThrow());
        m_doorway.enter(m_anna, needsKey);
        waitForArrival();

        assertTrue(isInside(m_anna));
    }

    @Test
    void anInvitedPlayerJoinsTheGroup()
    {
        Expedition group = openWithAnna();

        m_doorway.invite(m_anna, m_ben, group);
        assertEquals(List.of("nest.invitation.received"), read(m_ben));
        m_doorway.enter(m_ben, CRYPT);
        waitForArrival();

        assertTrue(isInside(m_ben));
        assertEquals(List.of(m_anna.getUniqueId(), m_ben.getUniqueId()), group.members());
        assertEquals(List.of("nest.invitation.sent", "nest.group.joined"), read(m_anna));
    }

    @Test
    void bothPlayersLearnWhyAnInvitationIsRefused()
    {
        Expedition group = openWithAnna();
        m_server.fighters().add(m_ben);

        m_doorway.invite(m_anna, m_ben, group);

        assertEquals(List.of("nest.refused.message"), read(m_ben));
        assertEquals(List.of("nest.invitation.refused"), read(m_anna));
        m_doorway.enter(m_ben, CRYPT);
        waitForArrival();
        assertFalse(isInside(m_ben));
    }

    @Test
    void anInvitationIsNotRepeated()
    {
        Expedition group = openWithAnna();
        m_doorway.invite(m_anna, m_ben, group);
        read(m_anna);

        m_doorway.invite(m_anna, m_ben, group);

        assertEquals(List.of("nest.invitation.pending"), read(m_anna));
        assertEquals(1, read(m_ben).size());
    }

    @Test
    void anInvitationMovesNobodyBeforeTheClickOnTheFrame()
    {
        Expedition group = openWithAnna();
        m_doorway.invite(m_anna, m_ben, group);

        waitForArrival();

        assertFalse(isInside(m_ben));
        assertEquals(m_server.overworld(), m_ben.getWorld());
    }

    @Test
    void aPlayerWithoutInvitationIsRefusedWhileAGroupIsInside()
    {
        openWithAnna();

        assertRefused(m_ben, CRYPT);
    }

    @Test
    void anInvitationLastsAsLongAsTheGroupWaitsInTheHall()
    {
        Expedition group = openWithAnna();
        m_doorway.invite(m_anna, m_ben, group);
        m_server.clock().advance(Duration.ofMinutes(14));

        m_doorway.enter(m_ben, CRYPT);
        waitForArrival();

        assertTrue(group.members().contains(m_ben.getUniqueId()));
    }

    @Test
    void anInvitationWorksOnce()
    {
        Expedition group = openWithAnna();
        m_doorway.invite(m_anna, m_ben, group);
        m_doorway.enter(m_ben, CRYPT);
        waitForArrival();
        m_server.expeditions().leave(m_ben);

        assertRefused(m_ben, CRYPT);
    }

    @Test
    void anInvitedPlayerWhoComesAfterTheStartStaysOutside()
    {
        Expedition group = openWithAnna();
        m_doorway.invite(m_anna, m_ben, group);
        m_server.expeditions().start(group, Difficulty.ESCAPE);

        assertRefused(m_ben, CRYPT);
    }

    @Test
    void anInvitedPlayerWhoComesAfterTheEndLeadsTheirOwnGroup()
    {
        Expedition group = openWithAnna();
        m_doorway.invite(m_anna, m_ben, group);
        m_server.expeditions().close("crypte");

        m_doorway.enter(m_ben, CRYPT);
        waitForArrival();

        assertTrue(m_server.expeditions().in("crypte").orElseThrow().isLedBy(m_ben.getUniqueId()));
    }

    @Test
    void theStartStopsTheInvitedPlayersOnTheirWay()
    {
        Expedition group = openWithAnna();
        m_doorway.invite(m_anna, m_ben, group);
        m_doorway.enter(m_ben, CRYPT);

        m_server.expeditions().start(group, Difficulty.ESCAPE);
        waitForArrival();

        assertFalse(isInside(m_ben));
        assertEquals(m_server.overworld(), m_ben.getWorld());
    }

    @Test
    void aMemberOfAnotherFactionIsRefused()
    {
        Expedition group = openWithAnna();
        m_server.faction().remove(m_ben.getUniqueId());

        m_doorway.invite(m_anna, m_ben, group);

        assertEquals(List.of("nest.invitation.refused"), read(m_anna));
    }

    @Test
    void theStaffSkipsTheRulesAndTheStart()
    {
        m_server.faction().clear();
        assertEquals(Optional.empty(), m_doorway.force(m_anna, TestNests.nest("laboratoire")));
        assertTrue(isInside(m_anna));
        assertEquals(Optional.of(Refusal.Reason.ALREADY_INSIDE), m_doorway.force(m_anna, CRYPT));

        Expedition group = m_server.expeditions().in("laboratoire").orElseThrow();
        m_server.expeditions().start(group, Difficulty.ESCAPE);
        m_anna.teleport(new Location(m_server.world(), 40, 20, 40));
        assertEquals(Optional.empty(), m_doorway.force(m_ben, TestNests.nest("laboratoire")));
        assertEquals(m_anna.getLocation(), m_ben.getLocation());
        assertTrue(group.members().contains(m_ben.getUniqueId()));
    }
}
