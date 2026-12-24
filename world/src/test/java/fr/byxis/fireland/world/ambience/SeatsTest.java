package fr.byxis.fireland.world.ambience;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collection;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.entity.ArmorStand;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class SeatsTest
{
    private final Seats m_seats = new Seats(Set.of(Material.PURPUR_STAIRS));
    private ServerMock m_server;
    private Block m_block;
    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_block = m_server.addSimpleWorld("world").getBlockAt(10, 70, 10);
        build(Material.OAK_STAIRS, Bisected.Half.BOTTOM);
        m_player = playerNextTo(1);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void build(Material _material, Bisected.Half _half)
    {
        Stairs stairs = (Stairs) _material.createBlockData();
        stairs.setHalf(_half);
        stairs.setFacing(BlockFace.NORTH);
        m_block.setBlockData(stairs);
    }

    private PlayerMock playerNextTo(double _distance)
    {
        PlayerMock player = m_server.addPlayer();
        player.teleport(m_block.getLocation().toCenterLocation().add(_distance, -0.5, 0));
        return player;
    }

    private void click(PlayerMock _player, ItemStack _item)
    {
        m_seats.onClick(new PlayerInteractEvent(_player, Action.RIGHT_CLICK_BLOCK, _item, m_block, BlockFace.UP,
                EquipmentSlot.HAND));
    }

    private Collection<ArmorStand> stands()
    {
        return m_block.getWorld().getEntitiesByClass(ArmorStand.class);
    }

    @Test
    void aPlayerSitsWithTheirBackToTheStep()
    {
        click(m_player, null);

        ArmorStand seat = stands().iterator().next();
        assertEquals(seat, m_player.getVehicle());
        assertEquals(0, seat.getLocation().getYaw());
        assertFalse(seat.isPersistent());
    }

    @Test
    void aPlayerNeedsAnEmptyHand()
    {
        click(m_player, new ItemStack(Material.BREAD));

        assertTrue(stands().isEmpty());
    }

    @Test
    void aPlayerMustBeNear()
    {
        click(playerNextTo(1.5), null);

        assertTrue(stands().isEmpty());
    }

    @Test
    void nobodySitsUnderAStaircase()
    {
        build(Material.OAK_STAIRS, Bisected.Half.TOP);

        click(m_player, null);

        assertTrue(stands().isEmpty());
    }

    @Test
    void nobodySitsOnALoot()
    {
        build(Material.PURPUR_STAIRS, Bisected.Half.BOTTOM);

        click(m_player, null);

        assertTrue(stands().isEmpty());
    }

    @Test
    void nobodySitsUnderABlock()
    {
        m_block.getRelative(BlockFace.UP).setType(Material.STONE);

        click(m_player, null);

        assertTrue(stands().isEmpty());
    }

    @Test
    void aSeatIsForOnePlayer()
    {
        PlayerMock second = playerNextTo(-1);
        click(m_player, null);
        click(second, null);

        assertFalse(second.isInsideVehicle());
        assertEquals(1, stands().size());
    }

    @Test
    void theSeatDisappearsWhenThePlayerStandsUp()
    {
        click(m_player, null);
        m_seats.clean();
        assertTrue(m_player.isInsideVehicle());

        m_player.leaveVehicle();
        m_seats.clean();
        assertTrue(stands().isEmpty());

        click(playerNextTo(1), null);
        assertEquals(1, stands().size());
    }

    @Test
    void thePlayerStandsUpWhenTheStaircaseIsGone()
    {
        click(m_player, null);
        m_block.setType(Material.AIR);

        m_seats.clean();

        assertTrue(stands().isEmpty());
    }
}
