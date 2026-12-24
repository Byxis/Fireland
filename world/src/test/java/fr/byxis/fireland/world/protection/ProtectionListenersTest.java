package fr.byxis.fireland.world.protection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ProtectionListenersTest
{
    private static final Protection PROTECTION =
            new Protection(Set.of("world"), Set.of(Material.FURNACE), Set.of(EntityType.PHANTOM));

    private ServerMock m_server;
    private World m_world;
    private World m_otherWorld;
    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_world = m_server.addSimpleWorld("world");
        m_otherWorld = m_server.addSimpleWorld("build");
        m_player = m_server.addPlayer();
        m_player.teleport(m_world.getSpawnLocation());
        Plugin plugin = MockBukkit.createMockPlugin();
        List.of(new PlayerActionListener(PROTECTION), new ItemFrameListener(PROTECTION), new NatureListener(PROTECTION))
                .forEach(listener -> m_server.getPluginManager().registerEvents(listener, plugin));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private <T extends Event & Cancellable> boolean isRefused(T _event)
    {
        m_server.getPluginManager().callEvent(_event);
        return _event.isCancelled();
    }

    private boolean isClickRefused(World _world, Material _block, Action _action)
    {
        Block block = _world.getBlockAt(0, 80, 0);
        block.setType(_block);
        return isRefused(new PlayerInteractEvent(m_player, _action, null, block, BlockFace.UP, EquipmentSlot.HAND));
    }

    @Test
    void aBlockedBlockStaysClosed()
    {
        assertTrue(isClickRefused(m_world, Material.FURNACE, Action.RIGHT_CLICK_BLOCK));
        assertFalse(isClickRefused(m_world, Material.FURNACE, Action.LEFT_CLICK_BLOCK));
        assertFalse(isClickRefused(m_world, Material.CHEST, Action.RIGHT_CLICK_BLOCK));
    }

    @Test
    void theRulesDoNotApplyInCreativeModeNorInTheOtherWorlds()
    {
        m_player.setGameMode(GameMode.CREATIVE);
        assertFalse(isClickRefused(m_world, Material.FURNACE, Action.RIGHT_CLICK_BLOCK));

        m_player.setGameMode(GameMode.SURVIVAL);
        m_player.teleport(m_otherWorld.getSpawnLocation());
        assertFalse(isClickRefused(m_otherWorld, Material.FURNACE, Action.RIGHT_CLICK_BLOCK));
    }

    @Test
    void anIronDoorDisappearsInsteadOfBeingPickedUp()
    {
        Item door = m_world.dropItem(m_player.getLocation(), new ItemStack(Material.IRON_DOOR));
        Item bread = m_world.dropItem(m_player.getLocation(), new ItemStack(Material.BREAD));

        assertTrue(isRefused(new EntityPickupItemEvent(m_player, door, 0)));
        assertTrue(door.isDead());
        assertFalse(isRefused(new EntityPickupItemEvent(m_player, bread, 0)));
    }

    private static EntityDamageByEntityEvent hit(Entity _target, Entity _cause)
    {
        return new EntityDamageByEntityEvent(_cause, _target, EntityDamageEvent.DamageCause.ENTITY_ATTACK,
                DamageSource.builder(DamageType.GENERIC).build(), 1);
    }

    @Test
    void anItemFrameSurvivesEveryCause()
    {
        ItemFrame frame = m_world.spawn(m_player.getLocation(), ItemFrame.class);
        Arrow arrow = m_world.spawn(m_player.getLocation(), Arrow.class);

        for (HangingBreakEvent.RemoveCause cause : HangingBreakEvent.RemoveCause.values())
        {
            assertTrue(isRefused(new HangingBreakEvent(frame, cause)), cause.name());
        }
        for (Entity cause : List.of(m_player, arrow))
        {
            assertTrue(isRefused(new HangingBreakByEntityEvent(frame, cause, HangingBreakEvent.RemoveCause.ENTITY)));
            assertTrue(isRefused(hit(frame, cause)));
        }
        assertTrue(isRefused(new EntityDamageEvent(frame, EntityDamageEvent.DamageCause.BLOCK_EXPLOSION,
                DamageSource.builder(DamageType.EXPLOSION).build(), 1)));
    }

    @Test
    void theStaffInCreativeModeBreaksAnItemFrame()
    {
        ItemFrame frame = m_world.spawn(m_player.getLocation(), ItemFrame.class);
        m_player.setGameMode(GameMode.CREATIVE);

        assertFalse(isRefused(new HangingBreakByEntityEvent(frame, m_player, HangingBreakEvent.RemoveCause.ENTITY)));
        assertFalse(isRefused(hit(frame, m_player)));
    }

    @Test
    void theOtherEntitiesAreHurt()
    {
        assertFalse(isRefused(hit(m_player, m_player)));
    }

    @Test
    void theBlockedCreaturesNeverAppearAndTheSilverfishAreSilent()
    {
        Entity silverfish = m_world.spawnEntity(m_player.getLocation(), EntityType.SILVERFISH);

        assertTrue(silverfish.isSilent());
        assertFalse(m_world.spawnEntity(m_player.getLocation(), EntityType.ZOMBIE).isSilent());
        assertTrue(isRefused(new EntitySpawnEvent(phantom(m_world))));
        assertFalse(isRefused(new EntitySpawnEvent(phantom(m_otherWorld))));
    }

    private static Entity phantom(World _world)
    {
        return _world.createEntity(_world.getSpawnLocation(), EntityType.PHANTOM.getEntityClass());
    }

    @Test
    void theVinesDoNotSpread()
    {
        assertTrue(isRefused(spread(Material.VINE)));
        assertFalse(isRefused(spread(Material.GRASS_BLOCK)));
    }

    private BlockSpreadEvent spread(Material _material)
    {
        Block block = m_world.getBlockAt(1, 80, 1);
        BlockState state = block.getState();
        state.setType(_material);
        return new BlockSpreadEvent(block, block.getRelative(BlockFace.UP), state);
    }

    @Test
    void theCoralsDoNotDie()
    {
        for (Material coral : List.of(Material.FIRE_CORAL, Material.TUBE_CORAL_FAN, Material.HORN_CORAL_WALL_FAN,
                Material.BRAIN_CORAL_BLOCK))
        {
            assertTrue(isRefused(fade(coral)), coral.name());
        }
        assertFalse(isRefused(fade(Material.ICE)));
    }

    private BlockFadeEvent fade(Material _material)
    {
        Block block = m_world.getBlockAt(2, 80, 2);
        block.setType(_material);
        return new BlockFadeEvent(block, block.getState());
    }

    @Test
    void aCobwebHurtsAPlayerFromHeadToFeet()
    {
        CobwebTask task = new CobwebTask(PROTECTION);
        Block feet = m_player.getLocation().getBlock();

        task.run(m_server.getOnlinePlayers());
        assertEquals(20, m_player.getHealth());

        feet.getRelative(BlockFace.UP).setType(Material.COBWEB);
        task.run(m_server.getOnlinePlayers());
        assertEquals(19.5, m_player.getHealth());

        m_player.setNoDamageTicks(0);
        m_player.setGameMode(GameMode.CREATIVE);
        task.run(m_server.getOnlinePlayers());
        assertEquals(19.5, m_player.getHealth());
    }
}
