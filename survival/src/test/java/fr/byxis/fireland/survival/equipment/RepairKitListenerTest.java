package fr.byxis.fireland.survival.equipment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class RepairKitListenerTest
{
    private final List<Player> m_repaired = new ArrayList<>();
    private PlayerMock m_player;
    private RepairKitListener m_listener;

    @BeforeEach
    void setUp()
    {
        m_player = MockBukkit.mock().addPlayer();
        m_listener = new RepairKitListener(EquipmentFixture.catalog(), m_repaired::add);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void hold(ItemStack _item)
    {
        m_player.getInventory().setItemInMainHand(_item);
    }

    private int countHeld()
    {
        return m_player.getInventory().getItemInMainHand().getAmount();
    }

    @Test
    void repairsTheWeaponsAndUsesOneKit()
    {
        hold(EquipmentFixture.create("weapon_repair_kit").add(2));

        m_listener.onUse(EquipmentFixture.rightClick(m_player));

        assertEquals(List.of(m_player), m_repaired);
        assertEquals(2, countHeld());
    }

    @Test
    void countsADoubleClickOnce()
    {
        hold(EquipmentFixture.create("weapon_repair_kit").add(2));

        m_listener.onUse(EquipmentFixture.rightClick(m_player));
        m_listener.onUse(EquipmentFixture.rightClick(m_player));

        assertEquals(1, m_repaired.size());
        assertEquals(2, countHeld());
    }

    @Test
    void ignoresAnOrdinaryIngot()
    {
        hold(ItemStack.of(Material.IRON_INGOT));

        m_listener.onUse(EquipmentFixture.rightClick(m_player));

        assertEquals(List.of(), m_repaired);
        assertEquals(1, countHeld());
    }
}
