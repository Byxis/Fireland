package fr.byxis.fireland.survival.equipment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.papermc.paper.math.Position;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Light;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class LampLightsTest
{
    private static final int GROUND = 4;

    private ServerMock m_server;
    private WalledWorld m_world;
    private Viewer m_holder;
    private Viewer m_friend;
    private LampLights m_lights;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_world = new WalledWorld();
        m_server.addWorld(m_world);
        m_world.loadChunk(0, 0);
        m_world.loadChunk(0, 1);
        darken(0);
        m_holder = join("Holder", 0);
        m_friend = join("Friend", 5);
        m_holder.getInventory().setItemInMainHand(lampOn());
        m_lights = new LampLights(EquipmentFixture.catalog(), EquipmentFixture.SETTINGS.lampBeam());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    /**
     * Put the night in front of a player. The fake server has a bright sky everywhere else.
     *
     * @param _x where the player stands
     */
    private void darken(int _x)
    {
        for (int z = 0; z <= EquipmentFixture.SETTINGS.lampBeam().range(); z++)
        {
            m_world.getBlockAt(_x, GROUND + 1, z).setLightFromSky((byte) 0);
        }
    }

    private Viewer join(String _name, int _x)
    {
        Viewer player = new Viewer(m_server, _name);
        m_server.addPlayer(player);
        player.teleport(new Location(m_world, _x + 0.5, GROUND, 0.5, 0, 0));
        return player;
    }

    private static ItemStack lampOn()
    {
        return Lamp.toggle(EquipmentFixture.create("flashlight"));
    }

    private void run()
    {
        m_lights.run(List.of(m_holder, m_friend));
    }

    @Test
    void lightsWhatTheHolderLooksAtForEverybodyAround()
    {
        run();

        assertEquals(List.of(7, 9, 11, 13), m_holder.levels());
        assertEquals(m_holder.m_blocks, m_friend.m_blocks);
    }

    @Test
    void stopsBeforeAWall()
    {
        m_world.m_wall = 5;
        run();

        assertEquals(List.of(7, 13), m_holder.levels());
        assertTrue(m_holder.m_blocks.keySet().stream().allMatch(place -> place.blockZ() < 5));
    }

    @Test
    void showsOnlyTheClosestLampsOfACrowd()
    {
        List<Viewer> crowd = new ArrayList<>(List.of(m_friend));
        for (int i = 0; i < 9; i++)
        {
            Viewer player = join("Crowd" + i, 6 + i);
            player.getInventory().setItemInMainHand(lampOn());
            crowd.add(player);
        }
        IntStream.rangeClosed(6, 14).forEach(this::darken);
        m_lights.run(crowd);

        Set<Integer> lampsSeen = m_friend.lights().keySet().stream().map(Position::blockX).collect(Collectors.toSet());
        assertEquals(IntStream.rangeClosed(6, 13).boxed().collect(Collectors.toSet()), lampsSeen);
    }

    @Test
    void addsNothingInTheDaylight()
    {
        m_holder.teleport(new Location(m_world, 3, GROUND, 0.5, 0, 0));
        run();

        assertEquals(List.of(), m_holder.levels());
    }

    @Test
    void neverChangesTheWorld()
    {
        run();

        assertFalse(m_holder.m_blocks.isEmpty());
        m_holder.m_blocks.keySet().forEach(place ->
                assertTrue(m_world.getBlockAt(place.blockX(), place.blockY(), place.blockZ()).isEmpty()));
    }

    @Test
    void sendsNothingWhileNothingMoves()
    {
        run();
        m_holder.m_packets = 0;
        run();

        assertEquals(0, m_holder.m_packets);
    }

    @Test
    void givesTheRealBlocksBackWhenTheLampLeavesTheHand()
    {
        run();
        Position light = m_holder.m_blocks.keySet().iterator().next();
        m_world.getBlockAt(light.blockX(), light.blockY(), light.blockZ()).setType(Material.STONE);
        m_holder.getInventory().setItemInMainHand(null);
        run();

        assertEquals(List.of(), m_holder.levels());
        assertEquals(Material.STONE, m_holder.m_blocks.get(light).getMaterial());
    }

    @Test
    void lightsFromTheOtherHandButNotForASpectatorOrALampThatIsOff()
    {
        m_holder.getInventory().setItemInMainHand(EquipmentFixture.create("flashlight"));
        run();
        assertEquals(List.of(), m_holder.levels());

        m_holder.getInventory().setItemInOffHand(lampOn());
        run();
        assertFalse(m_holder.levels().isEmpty());

        m_holder.setGameMode(GameMode.SPECTATOR);
        run();
        assertEquals(List.of(), m_holder.levels());
    }

    @Test
    void isNotSeenFromFarAwayOrWhenTheHolderIsHidden()
    {
        m_friend.teleport(new Location(m_world, 100, GROUND, 0));
        run();
        assertEquals(List.of(), m_friend.levels());
        assertFalse(m_holder.levels().isEmpty());

        m_friend.teleport(m_holder.getLocation());
        m_friend.hidePlayer(MockBukkit.createMockPlugin(), m_holder);
        run();
        assertEquals(List.of(), m_friend.levels());
    }

    @Test
    void lightsTheWaterWithoutRemovingIt()
    {
        Location eyes = m_holder.getEyeLocation();
        m_world.getBlockAt(eyes.getBlockX(), eyes.getBlockY(), eyes.getBlockZ() + 2).setType(Material.WATER);
        run();

        assertEquals(1, m_holder.lights().values().stream().filter(Light::isWaterlogged).count());
    }

    /** The fake server cannot look for a wall, so the test says how far it is. */
    private static final class WalledWorld extends WorldMock
    {
        private int m_wall;

        @Override
        public RayTraceResult rayTraceBlocks(Location _start, Vector _direction, double _distance, FluidCollisionMode _fluids,
                                             boolean _ignoresPassable)
        {
            return m_wall == 0 ? null
                    : new RayTraceResult(_start.toVector().add(_direction.clone().multiply(m_wall - _start.getZ())));
        }
    }

    private static final class Viewer extends PlayerMock
    {
        private final Map<Position, BlockData> m_blocks = new HashMap<>();
        private int m_packets;

        private Viewer(ServerMock _server, String _name)
        {
            super(_server, _name, UUID.randomUUID());
        }

        @Override
        public void sendMultiBlockChange(Map<? extends Position, BlockData> _changes)
        {
            m_packets++;
            m_blocks.putAll(_changes);
        }

        private Map<Position, Light> lights()
        {
            return m_blocks.entrySet().stream().filter(block -> block.getValue() instanceof Light)
                    .collect(Collectors.toMap(Map.Entry::getKey, block -> (Light) block.getValue()));
        }

        private List<Integer> levels()
        {
            return lights().values().stream().map(Light::getLevel).sorted().toList();
        }
    }
}
