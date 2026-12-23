package fr.byxis.fireland.survival.stealth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.items.ItemCatalog;
import java.time.Duration;
import java.time.Instant;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Wolf;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class StealthListenerTest
{
    private Instant m_now = Instant.parse("2027-01-01T12:00:00Z");
    private PlayerMock m_player;
    private ItemCatalog m_items;
    private Traces m_traces;
    private StealthReader m_reader;
    private StealthListener m_listener;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        m_player = server.addPlayer();
        m_player.setOnGround(true);
        m_items = StealthFixture.catalog();
        StealthRules rules = new StealthRules(StealthFixture.SETTINGS);
        m_traces = new Traces(StealthFixture.SETTINGS.traceDurations(), () -> m_now);
        m_reader = new StealthReader(rules, StealthFixture.SETTINGS.camouflage(), m_traces, m_items);
        m_listener = new StealthListener(m_traces, m_reader, rules, new Monsters(StealthFixture.SETTINGS.otherMonsters()));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private double score()
    {
        return m_reader.read(m_player).score();
    }

    private void walk()
    {
        Location from = m_player.getLocation();
        m_listener.onMove(new PlayerMoveEvent(m_player, from, from.clone().add(0.1, 0, 0)));
    }

    private Entity spawn(EntityType _type, double _distance)
    {
        return m_player.getWorld().spawnEntity(m_player.getLocation().add(_distance, 0, 0), _type);
    }

    private boolean notices(Entity _entity, EntityTargetEvent.TargetReason _reason)
    {
        EntityTargetEvent event = new EntityTargetEvent(_entity, m_player, _reason);
        m_listener.onTarget(event);
        return !event.isCancelled();
    }

    private boolean notices(EntityType _type, double _distance)
    {
        return notices(spawn(_type, _distance), EntityTargetEvent.TargetReason.CLOSEST_PLAYER);
    }

    @Test
    void aMovementCountsForHalfASecond()
    {
        walk();
        assertEquals(70, score());

        m_now = m_now.plus(Duration.ofMillis(500));

        assertEquals(100, score());
    }

    @Test
    void turningTheHeadIsNotAMovement()
    {
        Location from = m_player.getLocation();
        Location to = from.clone();
        to.setYaw(90);

        m_listener.onMove(new PlayerMoveEvent(m_player, from, to));

        assertEquals(100, score());
    }

    @Test
    void aMealCosts()
    {
        m_listener.onConsume(new PlayerItemConsumeEvent(m_player, ItemStack.of(Material.BREAD), EquipmentSlot.HAND));

        assertEquals(85, score());
    }

    @Test
    void readsWhatThePlayerDoes()
    {
        m_player.setSprinting(true);
        assertEquals(50, score());

        m_player.setSprinting(false);
        m_player.setOnGround(false);
        assertEquals(80, score());
    }

    @Test
    void aFlyingMemberOfTheStaffIsNotInTheAir()
    {
        m_player.setAllowFlight(true);
        m_player.setFlying(true);
        m_player.setOnGround(false);

        assertEquals(100, score());
    }

    @Test
    void aLampThatIsOnCostsInBothHands()
    {
        m_player.getInventory().setItemInMainHand(ItemStack.of(Material.END_ROD));
        assertEquals(80, score());
        assertTrue(m_reader.read(m_player).hasLamp());

        m_player.getInventory().setItemInMainHand(ItemStack.of(Material.RABBIT_HIDE));
        m_player.getInventory().setItemInOffHand(ItemStack.of(Material.END_ROD));
        assertEquals(80, score());
    }

    @Test
    void readsTheCamouflageThatIsWorn()
    {
        m_player.setSprinting(true);
        m_player.getInventory().setChestplate(m_items.create("ghillie_chestplate", 1).orElseThrow());

        assertEquals(60, score());
        assertTrue(m_reader.read(m_player).isCamouflaged());
    }

    @Test
    void anOrdinaryGoldenArmorHidesNothing()
    {
        m_player.setSprinting(true);
        m_player.getInventory().setChestplate(ItemStack.of(Material.GOLDEN_CHESTPLATE));

        assertEquals(50, score());
        assertFalse(m_reader.read(m_player).isCamouflaged());
    }

    @Test
    void everyMonsterFollowsTheRule()
    {
        walk();

        assertTrue(notices(EntityType.ZOMBIE, 7));
        assertFalse(notices(EntityType.ZOMBIE, 8));
        assertFalse(notices(EntityType.SKELETON, 8));
        assertFalse(notices(EntityType.IRON_GOLEM, 8));
        assertFalse(notices(EntityType.WOLF, 8));
    }

    @Test
    void leavesThePets()
    {
        Wolf wolf = (Wolf) spawn(EntityType.WOLF, 8);
        wolf.setTamed(true);

        assertTrue(notices(wolf, EntityTargetEvent.TargetReason.CLOSEST_PLAYER));
    }

    @Test
    void aMonsterAnswersThePlayerWhoHitsIt()
    {
        assertTrue(notices(spawn(EntityType.ZOMBIE, 2), EntityTargetEvent.TargetReason.TARGET_ATTACKED_ENTITY));
    }

    @Test
    void forgetsAPlayerWhoLeaves()
    {
        m_traces.leave(m_player.getUniqueId(), Trace.SHOT);

        m_listener.onQuit(new PlayerQuitEvent(m_player, Component.empty(),
                PlayerQuitEvent.QuitReason.DISCONNECTED));

        assertFalse(m_reader.read(m_player).hasFired());
    }
}
