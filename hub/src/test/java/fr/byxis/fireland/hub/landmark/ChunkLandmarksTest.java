package fr.byxis.fireland.hub.landmark;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.ItemFrame;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class ChunkLandmarksTest
{
    private World m_map;
    private World m_build;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        m_map = server.addSimpleWorld("world");
        m_build = server.addSimpleWorld("build");
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private boolean isBroken(Landmark _landmark)
    {
        return _landmark.isBrokenBy(Blocks.of(m_map), Blocks.of(m_build));
    }

    @Test
    void aContainerWithItemsMustStay()
    {
        Block block = m_map.getBlockAt(1, 64, 1);
        block.setType(Material.CHEST);
        Chest chest = (Chest) block.getState();
        Block sign = m_map.getBlockAt(2, 64, 1);
        sign.setType(Material.OAK_SIGN);
        assertEquals(List.of(), ChunkLandmarks.containersAmong(Stream.of(chest, sign.getState())).toList());

        chest.getInventory().addItem(new ItemStack(Material.APPLE));
        Landmark found = ChunkLandmarks.containersAmong(Stream.<BlockState>of(chest)).findFirst().orElseThrow();

        assertEquals(LandmarkKind.CONTAINER, found.kind());
        assertEquals("chest", found.name());
        assertTrue(isBroken(found));
        m_build.getBlockAt(1, 64, 1).setType(Material.CHEST);
        assertFalse(isBroken(found));
    }

    @Test
    void theWallOfANestMustStay()
    {
        m_map.getBlockAt(1, 64, 0).setType(Material.STONE);
        ItemFrame frame = m_map.spawn(new Location(m_map, 1.5, 64.5, 1.03), ItemFrame.class);
        frame.setFacingDirection(BlockFace.SOUTH, true);
        ArmorStand other = m_map.spawn(new Location(m_map, 3, 64, 3), ArmorStand.class);
        ChunkLandmarks landmarks = new ChunkLandmarks(entity -> Optional.of("cave"));

        List<Landmark> found = landmarks.nestsAmong(List.of(frame, other)).toList();

        assertEquals(1, found.size());
        assertEquals("cave", found.getFirst().name());
        assertTrue(isBroken(found.getFirst()));
        m_build.getBlockAt(1, 64, 0).setType(Material.BRICKS);
        assertFalse(isBroken(found.getFirst()));
        assertEquals(0, new ChunkLandmarks(entity -> Optional.empty()).nestsAmong(List.of(frame)).count());
    }

    @Test
    void whatIsAlreadyBrokenIsNotANewProblem()
    {
        Landmark landmark = new Landmark(LandmarkKind.NOTE, "", 1, 64, 1,
                ChunkLandmarks.sameBlock(1, 64, 1, Material.SMALL_AMETHYST_BUD));

        assertFalse(isBroken(landmark));
        m_map.getBlockAt(1, 64, 1).setType(Material.SMALL_AMETHYST_BUD);
        assertTrue(isBroken(landmark));
    }
}
