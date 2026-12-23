package fr.byxis.fireland.nest.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.nest.NestServer;
import fr.byxis.fireland.nest.TestNests;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.expedition.NestWorld;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Item;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class PresenceListenerTest
{
    private static final Nest CRYPT = TestNests.nest("crypte");

    private NestServer m_server;
    private PresenceListener m_listener;
    private PlayerMock m_anna;
    private PlayerMock m_ben;
    private Expedition m_group;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new NestServer();
        m_listener = new PresenceListener(m_server.expeditions(), m_server.exits(), new NestWorld(m_server.world()),
                m_server.links());
        m_anna = m_server.joinInside("Anna");
        m_ben = m_server.joinInside("Ben");
        m_group = m_server.open(CRYPT, m_anna, m_ben);
        m_server.economy().get().getPluginManager().registerEvents(m_listener, m_server.economy().plugin());
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private PlayerDeathEvent death(PlayerMock _player)
    {
        return new PlayerDeathEvent(_player, DamageSource.builder(DamageType.GENERIC).build(),
                new ArrayList<>(List.of(new ItemStack(Material.STONE))), 0, 0, 0, 0, Component.empty(), true);
    }

    private void quit(PlayerQuitEvent.QuitReason _reason)
    {
        m_listener.onQuit(new PlayerQuitEvent(m_anna, Component.empty(), _reason));
    }

    private void kick(PlayerKickEvent.Cause _cause)
    {
        m_listener.onKick(new PlayerKickEvent(m_anna, Component.empty(), Component.empty(), _cause));
        quit(PlayerQuitEvent.QuitReason.KICKED);
    }

    @Test
    void aForgivenDeathKeepsTheInventory()
    {
        m_server.expeditions().start(m_group, Difficulty.ESCAPE);
        PlayerDeathEvent event = death(m_anna);

        m_listener.onDeath(event);
        m_listener.afterDeath(event);

        assertTrue(event.getKeepInventory());
        assertTrue(event.getDrops().isEmpty());
        assertEquals(List.of(m_ben.getUniqueId()), m_group.members());
    }

    @Test
    void aDeathInAHardDifficultyTakesTheInventory()
    {
        m_server.expeditions().start(m_group, Difficulty.DEADLY_EMBRACE);
        PlayerDeathEvent event = death(m_anna);

        m_listener.onDeath(event);

        assertFalse(event.getKeepInventory());
        assertEquals(1, event.getDrops().size());
    }

    @Test
    void aDisconnectionDuringTheExpeditionKills()
    {
        m_server.expeditions().start(m_group, Difficulty.DEADLY_EMBRACE);

        quit(PlayerQuitEvent.QuitReason.DISCONNECTED);

        assertTrue(m_anna.isDead());
        assertEquals(List.of(m_ben.getUniqueId()), m_group.members());
    }

    @ParameterizedTest
    @EnumSource(value = PlayerKickEvent.Cause.class, names = {"DUPLICATE_LOGIN", "SPAM", "FLYING_PLAYER", "IDLING"})
    void aKickThatThePlayerCausesKills(PlayerKickEvent.Cause _cause)
    {
        m_server.expeditions().start(m_group, Difficulty.DEADLY_EMBRACE);

        kick(_cause);

        assertTrue(m_anna.isDead());
    }

    @Test
    void aKickByTheStaffOrAMemberOfTheStaffOnlyLeaves()
    {
        m_server.expeditions().start(m_group, Difficulty.DEADLY_EMBRACE);
        kick(PlayerKickEvent.Cause.KICK_COMMAND);
        assertFalse(m_anna.isDead());
        assertEquals(m_server.overworld(), m_anna.getWorld());

        m_ben.setGameMode(GameMode.CREATIVE);
        m_listener.onQuit(new PlayerQuitEvent(m_ben, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
        assertFalse(m_ben.isDead());
        assertTrue(m_server.expeditions().in("crypte").isEmpty());
    }

    @Test
    void aDisconnectionInTheHallOrAfterTheEndBringsBackToTheEntrance()
    {
        quit(PlayerQuitEvent.QuitReason.DISCONNECTED);
        assertFalse(m_anna.isDead());
        assertEquals(m_server.overworld(), m_anna.getWorld());

        m_server.expeditions().start(m_group, Difficulty.DEADLY_EMBRACE);
        m_server.expeditions().finish("crypte");
        m_listener.onQuit(new PlayerQuitEvent(m_ben, Component.empty(), PlayerQuitEvent.QuitReason.TIMED_OUT));
        assertFalse(m_ben.isDead());
        assertEquals(m_server.overworld(), m_ben.getWorld());
    }

    @Test
    void aPlayerWhoAppearsInsideGoesToTheRespawnPoint()
    {
        PlayerMock carl = m_server.joinInside("Carl");
        m_listener.onJoin(new PlayerJoinEvent(carl, Component.empty()));
        assertEquals(m_server.overworld(), carl.getWorld());

        PlayerMock dina = m_server.joinInside("Dina");
        dina.setGameMode(GameMode.SPECTATOR);
        m_listener.onJoin(new PlayerJoinEvent(dina, Component.empty()));
        assertEquals(m_server.world(), dina.getWorld());
    }

    @Test
    void noItemOnTheGroundOfTheNestsIsSaved()
    {
        Item inside = m_server.world().dropItem(new Location(m_server.world(), 0, 20, 0),
                new ItemStack(Material.DIRT));
        Item outside = m_server.overworld().dropItem(new Location(m_server.overworld(), 0, 20, 0),
                new ItemStack(Material.DIRT));
        inside.setPersistent(true);
        outside.setPersistent(true);

        m_listener.onItem(new ItemSpawnEvent(inside));
        m_listener.onItem(new ItemSpawnEvent(outside));

        assertFalse(inside.isPersistent());
        assertTrue(outside.isPersistent());
    }

    @Test
    void anyOtherWayOutLeavesTheGroup()
    {
        m_anna.teleport(new Location(m_server.overworld(), 0, 64, 0));

        assertEquals(List.of(m_ben.getUniqueId()), m_group.members());
        assertFalse(m_server.exits().isProtected(m_anna.getUniqueId()));
    }

    @Test
    void aPlayerWhoLeavesNeitherGivesNorReceivesDamage()
    {
        m_server.expeditions().leave(m_anna);

        assertTrue(isCancelled(m_anna, m_ben));
        assertTrue(isCancelled(m_ben, m_anna));
        m_server.clock().advance(Duration.ofSeconds(5));
        assertFalse(isCancelled(m_anna, m_ben));
    }

    private boolean isCancelled(PlayerMock _victim, PlayerMock _attacker)
    {
        EntityDamageEvent event = new EntityDamageEvent(_victim, EntityDamageEvent.DamageCause.ENTITY_ATTACK,
                DamageSource.builder(DamageType.PLAYER_ATTACK).withDirectEntity(_attacker).withCausingEntity(_attacker)
                        .build(), 1);
        m_listener.onDamage(event);
        return event.isCancelled();
    }
}
