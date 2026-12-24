package fr.byxis.fireland.world.ambience;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class LootSoundListenerTest
{
    private final LootSoundListener m_listener =
            new LootSoundListener(Map.of(Material.PURPUR_STAIRS, new LootSound("block.iron_door.open", 1)));
    private PlayerMock m_player;
    private Block m_block;

    @BeforeEach
    void setUp()
    {
        m_player = MockBukkit.mock().addPlayer();
        m_block = m_player.getLocation().getBlock();
        m_block.setType(Material.PURPUR_STAIRS);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private int heard(Action _action, EquipmentSlot _hand)
    {
        m_player.clearSounds();
        PlayerInteractEvent event = new PlayerInteractEvent(m_player, _action, null, m_block, BlockFace.UP, _hand);
        event.setCancelled(true);
        m_listener.onClick(event);
        return m_player.getHeardSounds().size();
    }

    @Test
    void aLootPlaysItsSoundOnceEvenWhenPhatLootsCancelsTheClick()
    {
        assertEquals(1, heard(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND));
        assertEquals(0, heard(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.OFF_HAND));
        assertEquals(0, heard(Action.LEFT_CLICK_BLOCK, EquipmentSlot.HAND));
    }

    @Test
    void theOtherBlocksAreSilent()
    {
        m_block.setType(Material.OAK_STAIRS);

        assertEquals(0, heard(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND));
    }
}
