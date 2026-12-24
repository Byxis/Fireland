package fr.byxis.fireland.nest.expedition;

import static fr.byxis.fireland.economy.EconomyServer.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.protection.Protections;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.token.TokensChangedEvent;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.items.ItemProvider;
import fr.byxis.fireland.nest.NestSchema;
import fr.byxis.fireland.nest.TestClock;
import fr.byxis.fireland.nest.TestNests;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Entrance;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.definition.Wave;
import fr.byxis.fireland.nest.entry.Refusal;
import fr.byxis.fireland.nest.reward.Completion;
import fr.byxis.fireland.nest.reward.CompletionRepository;
import fr.byxis.fireland.nest.reward.Completions;
import fr.byxis.fireland.nest.reward.GivenReward;
import fr.byxis.fireland.nest.reward.RewardLinks;
import fr.byxis.fireland.nest.reward.Rewards;
import fr.byxis.fireland.nest.wave.Monsters;
import fr.byxis.fireland.nest.wave.WaveId;
import fr.byxis.fireland.nest.wave.WaveSpawner;
import io.papermc.paper.math.FinePosition;
import io.papermc.paper.math.Position;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.BiConsumer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.ItemMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class ExpeditionServiceTest
{
    private static final Nest CRYPT = TestNests.nest("crypte");
    private static final Nest LABORATORY = TestNests.nest("laboratoire");
    private static final WaveId ROOM = new WaveId("crypte", "room1");
    private static final Wave WAVE = new Wave("Infecte", 5, true, Position.FINE_ZERO, 0, 0, 1, List.of());
    private static final GivenReward ALL = new GivenReward(12, 500, TestNests.REWARD.item(), TestNests.REWARD.pet());

    private final TestClock m_clock = new TestClock();
    private final List<UUID> m_monsters = new ArrayList<>();
    private final List<String> m_given = new ArrayList<>();
    private final List<Item> m_drops = new ArrayList<>();
    private boolean m_isBloodMoon;
    private EconomyServer m_server;
    private WorldMock m_overworld;
    private WorldMock m_world;
    private SessionStore<Completions> m_completions;
    private WaveSpawner m_waves;
    private Protections m_protections;
    private ExpeditionService m_service;
    private PlayerMock m_anna;
    private PlayerMock m_ben;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_overworld = m_server.get().addSimpleWorld("world");
        m_world = new DropWorld();
        m_world.setName("essaim");
        m_server.get().addWorld(m_world);
        NestSchema.migrate(new MigrationRunner(m_server.database().get(), EconomyServer.logger()));
        m_completions = m_server.sessions().add(new CompletionRepository(m_server.database().get()));
        m_waves = new WaveSpawner(TestNests.SETTINGS.sizes(), new FakeMonsters(), line ->
        {
        }, EconomyServer.logger());
        BiConsumer<Player, String> permission = (player, name) ->
        {
            m_given.add(player.getName() + " " + name);
            player.addAttachment(m_server.plugin(), name, true);
        };
        Rewards rewards = new Rewards(m_completions, m_server.tokens(), new ItemCatalog(
                Map.of(TestNests.REWARD.item(), ItemCategory.values()[0]), List.of(new FakeItems())),
                new RewardLinks((player, points) -> m_given.add(player.getName() + " " + points), permission),
                TestNests.SETTINGS, EconomyServer.logger());
        m_protections = new Protections(m_server.messages(), m_clock);
        Exits exits = new Exits(player -> new Location(m_overworld, 0, 70, 0), m_protections, EconomyServer.logger());
        m_service = new ExpeditionService(TestNests.SETTINGS, new NestWorld(m_world), m_waves, rewards, exits,
                new Revivals(m_server.plugin(), TestNests.SETTINGS.revivalPermission()),
                new GroupMessages(m_server.messages()), m_server.events(), () -> m_isBloodMoon, m_clock);
        m_anna = arrive("Anna");
        m_ben = arrive("Ben");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private PlayerMock arrive(String _name)
    {
        PlayerMock player = m_server.join(_name);
        player.teleport(new Location(m_world, 0.5, 20, 0.5));
        player.addAttachment(m_server.plugin(), "reviveme.revive", true);
        read(player);
        return player;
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
        m_clock.advance(_duration);
        m_service.tick();
    }

    private <T extends Event> List<T> events(Class<T> _type)
    {
        return m_server.events().events().stream().filter(_type::isInstance).map(_type::cast).toList();
    }

    private Set<Integer> poweredBlocks()
    {
        Set<Integer> blocks = new TreeSet<>();
        for (int x = 0; x <= 5; x++)
        {
            if (m_world.getBlockAt(x, 10, 0).getType() == Material.REDSTONE_BLOCK)
            {
                blocks.add(x);
                m_world.getBlockAt(x, 10, 0).setType(Material.AIR);
            }
        }
        return blocks;
    }

    private void assertOutside(PlayerMock _player)
    {
        assertEquals(m_overworld, _player.getWorld());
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
        m_service.join(arrive("Carl"), group);
        m_service.join(arrive("Dina"), group);

        assertEquals(Optional.of(Refusal.Reason.FULL), m_service.join(arrive("Emma"), group));
        assertEquals(4, group.members().size());
    }

    @Test
    void nobodyJoinsAfterTheStartOrTheEnd()
    {
        Expedition group = start(Difficulty.ESCAPE);
        PlayerMock carl = arrive("Carl");

        assertEquals(Optional.of(Refusal.Reason.STARTED), m_service.join(carl, group));
        m_service.close("crypte");
        assertEquals(Optional.of(Refusal.Reason.INVITATION_OVER), m_service.join(carl, group));
    }

    @Test
    void theStartPowersTheMapAndIsAnnounced()
    {
        Expedition group = start(Difficulty.DEADLY_EMBRACE);

        assertEquals(Set.of(0, 1, 2, 4), poweredBlocks());
        assertTrue(group.isInProgress());
        ExpeditionStartedEvent event = events(ExpeditionStartedEvent.class).getFirst();
        assertEquals("crypte", event.getNest());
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

        m_isBloodMoon = true;
        assertEquals(Optional.empty(), m_service.start(group, Difficulty.BLOOD_MOON));
        m_isBloodMoon = false;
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
        assertEquals(List.of(), events(ExpeditionLostEvent.class));
    }

    @Test
    void anExpeditionLastsTwoHoursAtMost()
    {
        start(Difficulty.DEADLY_EMBRACE);
        m_waves.start(ROOM, WAVE, 2);
        m_waves.tick();
        poweredBlocks();

        advance(Duration.ofHours(2));

        assertOutside(m_anna);
        assertOutside(m_ben);
        assertEquals(List.of(), m_monsters);
        assertEquals(Set.of(0), poweredBlocks());
        ExpeditionLostEvent event = events(ExpeditionLostEvent.class).getFirst();
        assertEquals(Duration.ofHours(2), event.getDuration());
        assertEquals(Optional.empty(), m_completions.find(m_anna.getUniqueId()).orElseThrow().in("crypte"));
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
        m_clock.advance(Duration.ofMinutes(40));

        assertTrue(m_service.finish("crypte"));

        ExpeditionWonEvent event = events(ExpeditionWonEvent.class).getFirst();
        assertEquals(Map.of(m_anna.getUniqueId(), ALL), event.getRewards());
        assertEquals(Duration.ofMinutes(40), event.getDuration());
        assertEquals(2, event.getPlayers().size());
        assertEquals(Optional.of(new Completion(m_clock.instant(), m_clock.instant(), 1)),
                m_completions.find(m_anna.getUniqueId()).orElseThrow().in("crypte"));
        assertEquals(12, events(TokensChangedEvent.class).getFirst().getAmount());
        assertEquals(1, m_anna.getInventory().all(Material.SLIME_BALL).size());
        assertEquals(List.of("Anna fireland.pet.aberration", "Anna 500"), m_given);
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

        assertEquals(1, events(ExpeditionWonEvent.class).size());
        assertEquals(Expedition.State.WON, group.state());
        advance(Duration.ofMinutes(1));
        assertOutside(m_anna);
        assertEquals(List.of(), events(ExpeditionLostEvent.class));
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
        m_clock.advance(Duration.ofDays(6));
        start(Difficulty.ESCAPE);
        m_service.finish("crypte");

        assertEquals(new GivenReward(0, 0, null, null),
                events(ExpeditionWonEvent.class).getLast().getRewards().get(m_anna.getUniqueId()));
        assertEquals(List.of("nest.expedition.won", "nest.reward.later"), read(m_anna));

        m_service.close("crypte");
        m_clock.advance(Duration.ofDays(1));
        start(Difficulty.ESCAPE);
        m_service.finish("crypte");
        assertEquals(new GivenReward(12, 500, TestNests.REWARD.item(), null),
                events(ExpeditionWonEvent.class).getLast().getRewards().get(m_anna.getUniqueId()));
    }

    @Test
    void theBloodMoonGivesFiveMoreTokens()
    {
        m_isBloodMoon = true;
        start(Difficulty.BLOOD_MOON);
        m_service.finish("crypte");

        assertEquals(17, events(TokensChangedEvent.class).getFirst().getAmount());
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

        assertEquals(1, m_drops.size());
        assertEquals(Material.SLIME_BALL, m_drops.getFirst().getItemStack().getType());
        assertEquals(m_anna.getUniqueId(), m_drops.getFirst().getOwner());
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
        assertTrue(m_protections.isProtected(m_anna));
        m_clock.advance(Duration.ofSeconds(5));
        m_protections.run(List.of(m_anna));
        assertFalse(m_protections.isProtected(m_anna));
        assertTrue(group.isLedBy(m_ben.getUniqueId()));
        assertEquals(List.of("nest.group.left", "nest.group.leader"), read(m_ben));
    }

    @Test
    void theOtherDifficultiesKeepThePlayersUntilTheEnd()
    {
        start(Difficulty.DEADLY_EMBRACE);

        assertEquals(Optional.of(Refusal.Reason.MUST_STAY), m_service.leave(m_anna));
        assertEquals(m_world, m_anna.getWorld());

        m_service.finish("crypte");
        assertEquals(Optional.empty(), m_service.leave(m_anna));
    }

    @Test
    void theNestIsFreeWhenTheLastPlayerDies()
    {
        start(Difficulty.ESCAPE);
        m_waves.start(ROOM, WAVE, 2);
        m_waves.tick();

        m_service.remove(m_anna);
        assertEquals(1, m_monsters.size());
        m_service.remove(m_ben);

        assertEquals(List.of(), m_monsters);
        assertEquals(1, events(ExpeditionLostEvent.class).size());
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

        assertEquals(m_overworld, m_anna.getWorld());
        assertEquals(70, m_anna.getLocation().getBlockY());
    }

    private final class DropWorld extends WorldMock
    {
        @Override
        public Item dropItem(Location _at, ItemStack _item)
        {
            m_drops.add(new OwnedItem(m_server.get(), _item));
            return m_drops.getLast();
        }
    }

    private static final class OwnedItem extends ItemMock
    {
        private UUID m_owner;

        OwnedItem(ServerMock _server, ItemStack _item)
        {
            super(_server, UUID.randomUUID(), _item);
        }

        @Override
        public void setOwner(UUID _owner)
        {
            m_owner = _owner;
        }

        @Override
        public UUID getOwner()
        {
            return m_owner;
        }
    }

    private final class FakeMonsters implements Monsters
    {
        @Override
        public Optional<UUID> spawn(String _type, FinePosition _at)
        {
            m_monsters.add(UUID.randomUUID());
            return Optional.of(m_monsters.getLast());
        }

        @Override
        public void remove(UUID _monster)
        {
            m_monsters.remove(_monster);
        }
    }

    private static final class FakeItems implements ItemProvider
    {
        @Override
        public Optional<ItemStack> create(String _id)
        {
            return Optional.of(new ItemStack(Material.SLIME_BALL));
        }

        @Override
        public Optional<String> identify(ItemStack _item)
        {
            return Optional.empty();
        }
    }
}
