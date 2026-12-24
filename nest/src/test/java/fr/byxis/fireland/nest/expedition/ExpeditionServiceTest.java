package fr.byxis.fireland.nest.expedition;

import static fr.byxis.fireland.economy.EconomyServer.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.economy.token.TokensChangedEvent;
import fr.byxis.fireland.nest.NestServer;
import fr.byxis.fireland.nest.TestNests;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Entrance;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.definition.Wave;
import fr.byxis.fireland.nest.entry.Refusal;
import fr.byxis.fireland.nest.reward.Completion;
import fr.byxis.fireland.nest.reward.GivenReward;
import fr.byxis.fireland.nest.wave.WaveId;
import io.papermc.paper.math.Position;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ExpeditionServiceTest
{
    private static final Nest CRYPT = TestNests.nest("crypte");
    private static final Nest LABORATORY = TestNests.nest("laboratoire");
    private static final WaveId ROOM = new WaveId("crypte", "room1");
    private static final Wave WAVE = new Wave("Infecte", 5, true, Position.FINE_ZERO, 0, 0, 1, List.of());
    private static final GivenReward ALL = new GivenReward(12, 500, TestNests.REWARD.item(), TestNests.REWARD.pet());

    private NestServer m_server;
    private ExpeditionService m_service;
    private PlayerMock m_anna;
    private PlayerMock m_ben;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new NestServer();
        m_service = m_server.expeditions();
        m_anna = m_server.joinInside("Anna");
        m_ben = m_server.joinInside("Ben");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private Expedition openWithBen()
    {
        assertEquals(Optional.empty(), m_service.open(m_anna, CRYPT));
        Expedition group = m_service.in("crypte").orElseThrow();
        assertEquals(Optional.empty(), m_service.join(m_ben, group));
        return group;
    }

    private Expedition start(Difficulty _difficulty)
    {
        Expedition group = openWithBen();
        assertEquals(Optional.empty(), m_service.start(group, _difficulty));
        read(m_anna);
        read(m_ben);
        return group;
    }

    private void advance(Duration _duration)
    {
        m_server.clock().advance(_duration);
        m_service.tick();
    }

    private Set<Integer> poweredBlocks()
    {
        Set<Integer> blocks = new TreeSet<>();
        for (int x = 0; x <= 5; x++)
        {
            if (m_server.world().getBlockAt(x, 10, 0).getType() == Material.REDSTONE_BLOCK)
            {
                blocks.add(x);
                m_server.world().getBlockAt(x, 10, 0).setType(Material.AIR);
            }
        }
        return blocks;
    }

    private void assertOutside(PlayerMock _player)
    {
        assertEquals(m_server.overworld(), _player.getWorld());
        assertEquals(100, _player.getLocation().getBlockX());
        assertEquals(Optional.empty(), m_service.of(_player.getUniqueId()));
    }

    @Test
    void aNestHoldsOneGroup()
    {
        m_service.open(m_anna, CRYPT);

        assertEquals(Optional.of(Refusal.Reason.OCCUPIED), m_service.open(m_ben, CRYPT));
        assertEquals(Optional.empty(), m_service.open(m_ben, LABORATORY));
        assertEquals(List.of("nest.group.welcome"), read(m_anna));
    }

    @Test
    void aGroupHasFourPlayers()
    {
        Expedition group = openWithBen();
        m_service.join(m_server.joinInside("Carl"), group);
        m_service.join(m_server.joinInside("Dina"), group);

        assertEquals(Optional.of(Refusal.Reason.FULL), m_service.join(m_server.joinInside("Emma"), group));
        assertEquals(4, group.members().size());
    }

    @Test
    void nobodyJoinsAfterTheStartOrTheEnd()
    {
        Expedition group = start(Difficulty.ESCAPE);
        PlayerMock carl = m_server.joinInside("Carl");

        assertEquals(Optional.of(Refusal.Reason.STARTED), m_service.join(carl, group));
        m_service.close("crypte");
        assertEquals(Optional.of(Refusal.Reason.INVITATION_OVER), m_service.join(carl, group));
    }

    @Test
    void theStaffAddsAPlayerAfterTheStartWithTheSameRules()
    {
        Expedition group = start(Difficulty.DEADLY_EMBRACE);
        PlayerMock carl = m_server.joinInside("Carl");

        assertEquals(Optional.empty(), m_service.forceJoin(carl, group));
        assertFalse(carl.hasPermission("reviveme.revive"));
        assertTrue(group.participants().contains(carl.getUniqueId()));
        m_service.forceJoin(m_server.joinInside("Dina"), group);
        assertEquals(Optional.of(Refusal.Reason.FULL), m_service.forceJoin(m_server.joinInside("Emma"), group));

        m_service.finish("crypte");
        assertTrue(m_server.given().toString().contains("Carl"));
    }

    @Test
    void whatAFinishedGroupLeftIsErasedExceptBesideAnotherGroup()
    {
        m_service.open(m_anna, CRYPT);
        m_service.open(m_ben, LABORATORY);
        m_ben.teleport(new Location(m_server.world(), 1000, 20, 0));
        Item left = m_server.world().dropItem(new Location(m_server.world(), 5, 20, 0),
                new ItemStack(Material.DIRT));
        Item near = m_server.world().dropItem(new Location(m_server.world(), 1010, 20, 0),
                new ItemStack(Material.DIRT));

        m_service.tick();
        assertTrue(left.isValid());
        m_service.remove(m_anna);
        m_service.tick();

        assertFalse(left.isValid());
        assertTrue(near.isValid());
    }

    @Test
    void theStartPowersTheMapAndIsAnnounced()
    {
        Expedition group = start(Difficulty.DEADLY_EMBRACE);

        assertEquals(Set.of(0, 1, 2, 4), poweredBlocks());
        assertTrue(group.isInProgress());
        ExpeditionStartedEvent event = m_server.events(ExpeditionStartedEvent.class).getFirst();
        assertEquals("crypte", event.getNest().id());
        assertEquals(Difficulty.DEADLY_EMBRACE, event.getDifficulty());
        assertEquals(Set.of(m_anna.getUniqueId(), m_ben.getUniqueId()), event.getPlayers());
    }

    @Test
    void aSecondStartChangesNothing()
    {
        Expedition group = start(Difficulty.ESCAPE);
        poweredBlocks();

        assertEquals(Optional.of(Refusal.Reason.STARTED), m_service.start(group, Difficulty.DEADLY_EMBRACE));
        assertEquals(Set.of(), poweredBlocks());
        assertEquals(Optional.of(Difficulty.ESCAPE), group.difficulty());
    }

    @Test
    void theBloodMoonIsNeededOnlyAtTheStart()
    {
        Expedition group = openWithBen();
        assertEquals(Optional.of(Refusal.Reason.NO_BLOOD_MOON), m_service.start(group, Difficulty.BLOOD_MOON));

        m_server.setBloodMoon(true);
        assertEquals(Optional.empty(), m_service.start(group, Difficulty.BLOOD_MOON));
        m_server.setBloodMoon(false);
        advance(Duration.ofMinutes(30));

        assertTrue(group.isInProgress());
        assertTrue(m_service.finish("crypte"));
    }

    @Test
    void theHallIsLeftAfterFifteenMinutes()
    {
        openWithBen();
        advance(Duration.ofMinutes(15).minusSeconds(1));
        assertTrue(m_service.in("crypte").isPresent());

        advance(Duration.ofSeconds(1));

        assertOutside(m_anna);
        assertOutside(m_ben);
        assertTrue(m_service.in("crypte").isEmpty());
        assertEquals(List.of(), m_server.events(ExpeditionLostEvent.class));
    }

    @Test
    void anExpeditionLastsTwoHoursAtMost()
    {
        start(Difficulty.DEADLY_EMBRACE);
        m_server.waves().start(ROOM, WAVE, 2);
        m_server.waves().tick();
        poweredBlocks();

        advance(Duration.ofHours(2));

        assertOutside(m_anna);
        assertOutside(m_ben);
        assertEquals(List.of(), m_server.monsters());
        assertEquals(Set.of(0), poweredBlocks());
        ExpeditionLostEvent event = m_server.events(ExpeditionLostEvent.class).getFirst();
        assertEquals(Duration.ofHours(2), event.getDuration());
        assertEquals(Optional.empty(), m_server.completions().find(m_anna.getUniqueId()).orElseThrow().in("crypte"));
    }

    @Test
    void theLastMinutesAreAnnouncedOnce()
    {
        start(Difficulty.ESCAPE);
        advance(Duration.ofMinutes(100));
        assertEquals(List.of(), read(m_anna));

        advance(Duration.ofMinutes(10));
        advance(Duration.ofSeconds(1));

        assertEquals(List.of("nest.group.minutes-left"), read(m_anna));
    }

    @Test
    void theVictoryRewardsTheLivingMembers()
    {
        start(Difficulty.ESCAPE);
        m_service.remove(m_ben);
        read(m_anna);
        m_server.clock().advance(Duration.ofMinutes(40));

        assertTrue(m_service.finish("crypte"));

        ExpeditionWonEvent event = m_server.events(ExpeditionWonEvent.class).getFirst();
        assertEquals(Map.of(m_anna.getUniqueId(), ALL), event.getRewards());
        assertEquals(Duration.ofMinutes(40), event.getDuration());
        assertEquals(2, event.getPlayers().size());
        assertEquals(Optional.of(new Completion(m_server.clock().instant(), m_server.clock().instant(), 1,
                        TestNests.REWARD.pet())),
                m_server.completions().find(m_anna.getUniqueId()).orElseThrow().in("crypte"));
        assertEquals(12, m_server.events(TokensChangedEvent.class).getFirst().getAmount());
        assertEquals(1, m_anna.getInventory().all(Material.SLIME_BALL).size());
        assertEquals(List.of("Anna 500"), m_server.given());
        assertTrue(m_anna.hasPermission(TestNests.REWARD.pet()));
        assertEquals(List.of("nest.expedition.won", "nest.reward.tokens", "nest.reward.item", "nest.reward.pet"),
                read(m_anna));
    }

    @Test
    void aSideMissionGivesNoSecondReward()
    {
        Expedition group = start(Difficulty.ESCAPE);
        m_service.finish("crypte");
        assertFalse(m_service.finish("crypte"));

        assertTrue(m_service.unfinish("crypte"));
        advance(Duration.ofMinutes(30));
        assertTrue(group.isInProgress());
        assertTrue(m_service.finish("crypte"));
        advance(Duration.ofMinutes(7));

        assertEquals(1, m_server.events(ExpeditionWonEvent.class).size());
        assertEquals(Expedition.State.WON, group.state());
        advance(Duration.ofMinutes(1));
        assertOutside(m_anna);
        assertEquals(List.of(), m_server.events(ExpeditionLostEvent.class));
    }

    @Test
    void aSideMissionCannotStartAfterTheTwoHours()
    {
        Expedition group = start(Difficulty.ESCAPE);
        advance(Duration.ofMinutes(119));
        m_service.finish("crypte");
        advance(Duration.ofMinutes(2));

        assertFalse(m_service.unfinish("crypte"));
        assertEquals(Expedition.State.WON, group.state());
    }

    @Test
    void onlyTheChestsRewardTheSameWeek()
    {
        start(Difficulty.ESCAPE);
        m_service.finish("crypte");
        m_service.close("crypte");
        m_server.clock().advance(Duration.ofDays(6));
        start(Difficulty.ESCAPE);
        m_service.finish("crypte");

        assertEquals(new GivenReward(0, 0, null, null),
                m_server.events(ExpeditionWonEvent.class).getLast().getRewards().get(m_anna.getUniqueId()));
        assertEquals(List.of("nest.expedition.won", "nest.reward.later"), read(m_anna));

        m_service.close("crypte");
        m_server.clock().advance(Duration.ofDays(1));
        start(Difficulty.ESCAPE);
        m_service.finish("crypte");
        assertEquals(new GivenReward(12, 500, TestNests.REWARD.item(), null),
                m_server.events(ExpeditionWonEvent.class).getLast().getRewards().get(m_anna.getUniqueId()));
    }

    @Test
    void theBloodMoonGivesFiveMoreTokens()
    {
        m_server.setBloodMoon(true);
        start(Difficulty.BLOOD_MOON);
        m_service.finish("crypte");

        assertEquals(17, m_server.events(TokensChangedEvent.class).getFirst().getAmount());
    }

    @Test
    void theTrophyFallsAtTheFeetOfAPlayerWithoutSpace()
    {
        for (int slot = 0; slot < m_anna.getInventory().getStorageContents().length; slot++)
        {
            m_anna.getInventory().setItem(slot, new ItemStack(Material.STONE, 64));
        }
        start(Difficulty.ESCAPE);

        m_service.finish("crypte");

        assertEquals(1, m_server.drops().size());
        assertEquals(Material.SLIME_BALL, m_server.drops().getFirst().getItemStack().getType());
        assertEquals(m_anna.getUniqueId(), m_server.drops().getFirst().getOwner());
    }

    @Test
    void finishNeedsAnExpedition()
    {
        assertFalse(m_service.finish("crypte"));
        openWithBen();

        assertFalse(m_service.finish("crypte"));
        assertFalse(m_service.unfinish("crypte"));
    }

    @Test
    void theForgivingDifficultyLetsAPlayerLeave()
    {
        Expedition group = start(Difficulty.ESCAPE);

        assertEquals(Optional.empty(), m_service.leave(m_anna));

        assertOutside(m_anna);
        assertTrue(m_server.protections().isProtected(m_anna));
        m_server.clock().advance(Duration.ofSeconds(5));
        m_server.protections().run(List.of(m_anna));
        assertFalse(m_server.protections().isProtected(m_anna));
        assertTrue(group.isLedBy(m_ben.getUniqueId()));
        assertEquals(List.of("nest.group.left", "nest.group.leader"), read(m_ben));
    }

    @Test
    void theOtherDifficultiesKeepThePlayersUntilTheEnd()
    {
        start(Difficulty.DEADLY_EMBRACE);

        assertEquals(Optional.of(Refusal.Reason.MUST_STAY), m_service.leave(m_anna));
        assertEquals(m_server.world(), m_anna.getWorld());

        m_service.finish("crypte");
        assertEquals(Optional.empty(), m_service.leave(m_anna));
    }

    @Test
    void theNestIsFreeWhenTheLastPlayerDies()
    {
        start(Difficulty.ESCAPE);
        m_server.waves().start(ROOM, WAVE, 2);
        m_server.waves().tick();

        m_service.remove(m_anna);
        assertEquals(1, m_server.monsters().size());
        m_service.remove(m_ben);

        assertEquals(List.of(), m_server.monsters());
        assertEquals(1, m_server.events(ExpeditionLostEvent.class).size());
        assertEquals(Optional.empty(), m_service.open(m_ben, CRYPT));
    }

    @Test
    void theRevivalIsForbiddenOnlyDuringAHardExpedition()
    {
        start(Difficulty.DEADLY_EMBRACE);
        assertFalse(m_anna.hasPermission("reviveme.revive"));

        m_service.finish("crypte");
        assertTrue(m_anna.hasPermission("reviveme.revive"));

        m_service.unfinish("crypte");
        assertFalse(m_anna.hasPermission("reviveme.revive"));

        m_service.remove(m_anna);
        assertTrue(m_anna.hasPermission("reviveme.revive"));
        m_service.close("crypte");
        assertTrue(m_ben.hasPermission("reviveme.revive"));
    }

    @Test
    void theForgivingDifficultyKeepsTheRevivalAndTheInventoryUntilTheWayOut()
    {
        Expedition group = openWithBen();
        assertFalse(group.keepsInventory());

        m_service.start(group, Difficulty.ESCAPE);
        assertTrue(group.keepsInventory());
        assertTrue(m_anna.hasPermission("reviveme.revive"));

        m_service.finish("crypte");
        assertTrue(group.keepsInventory());
    }

    @Test
    void anEntranceInAnUnknownWorldUsesTheRespawnPoint()
    {
        Nest broken = new Nest("crypte", CRYPT.name(), CRYPT.icon(), 5, true, CRYPT.opening(), List.of(),
                CRYPT.reward(), null, CRYPT.hall(),
                new Entrance("nowhere", Position.FINE_ZERO), CRYPT.signals(), Map.of());
        m_service.open(m_anna, broken);

        m_service.closeAll();

        assertEquals(m_server.overworld(), m_anna.getWorld());
        assertEquals(70, m_anna.getLocation().getBlockY());
    }
}
