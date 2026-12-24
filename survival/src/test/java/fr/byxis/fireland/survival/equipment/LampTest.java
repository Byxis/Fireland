package fr.byxis.fireland.survival.equipment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.TestMessages;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class LampTest
{
    private static final int SECONDS = 1000;

    private PlayerMock m_player;
    private PlayerInventory m_inventory;
    private Inventory m_chest;
    private LampListener m_listener;
    private LampTask m_task;

    @BeforeEach
    void setUp()
    {
        m_player = MockBukkit.mock().addPlayer();
        m_inventory = m_player.getInventory();
        m_chest = Bukkit.createInventory(null, 9);
        m_listener = new LampListener(EquipmentFixture.catalog(), EquipmentFixture.SETTINGS.rechargeable(), TestMessages.create());
        m_task = new LampTask(EquipmentFixture.catalog(), EquipmentFixture.SETTINGS.lampDuration());
        m_inventory.setItemInMainHand(EquipmentFixture.create("flashlight"));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private PlayerInteractEvent use()
    {
        PlayerInteractEvent event = EquipmentFixture.rightClick(m_player);
        m_listener.onUse(event);
        return event;
    }

    private void waitForTheNextClick()
    {
        m_player.setCooldown(Material.END_ROD, 0);
        m_player.setCooldown(Material.RABBIT_HIDE, 0);
    }

    private void runSeconds(int _seconds)
    {
        for (int second = 0; second < _seconds; second++)
        {
            m_task.run(List.of(m_player));
        }
    }

    private InventoryClickEvent recharge(ItemStack _cursor, ItemStack _item)
    {
        m_chest.setItem(0, _item);
        m_player.openInventory(m_chest);
        InventoryClickEvent event = new InventoryClickEvent(m_player.getOpenInventory(), InventoryType.SlotType.CONTAINER, 0,
                ClickType.LEFT, InventoryAction.SWAP_WITH_CURSOR);
        m_player.setItemOnCursor(_cursor);
        m_listener.onRecharge(event);
        return event;
    }

    @Test
    void turnsOnAndOffWithoutPlacingIt()
    {
        assertEquals(Event.Result.DENY, use().useItemInHand());
        assertEquals(Material.END_ROD, m_inventory.getItemInMainHand().getType());

        waitForTheNextClick();
        use();
        assertEquals(Material.RABBIT_HIDE, m_inventory.getItemInMainHand().getType());
        assertEquals(1, m_inventory.getItemInMainHand().getItemMeta().getCustomModelData());
    }

    @Test
    void waitsBetweenTwoClicks()
    {
        use();

        assertEquals(Event.Result.DENY, use().useItemInHand());
        assertEquals(Material.END_ROD, m_inventory.getItemInMainHand().getType());
    }

    @Test
    void ignoresALeftClickAndAnOrdinaryObject()
    {
        m_listener.onUse(EquipmentFixture.click(m_player, EquipmentSlot.HAND, Action.LEFT_CLICK_AIR));
        assertEquals(Material.RABBIT_HIDE, m_inventory.getItemInMainHand().getType());

        m_inventory.setItemInMainHand(ItemStack.of(Material.RABBIT_HIDE));
        use();
        assertEquals(Material.RABBIT_HIDE, m_inventory.getItemInMainHand().getType());
    }

    @Test
    void turnsOffAfterItsBattery()
    {
        use();

        runSeconds(SECONDS - 1);
        assertEquals(Material.END_ROD, m_inventory.getItemInMainHand().getType());
        runSeconds(2);
        assertEquals(Material.RABBIT_HIDE, m_inventory.getItemInMainHand().getType());

        waitForTheNextClick();
        use();
        assertEquals(Material.RABBIT_HIDE, m_inventory.getItemInMainHand().getType());
        assertTrue(m_player.nextMessage().contains("equipment.lamp-empty"));
    }

    @Test
    void usesItsBatteryOnlyInAHand()
    {
        use();
        ItemStack lamp = m_inventory.getItemInMainHand();
        m_inventory.setItemInMainHand(null);
        m_inventory.setItem(20, lamp);
        runSeconds(10);
        assertEquals(Durability.FULL, Durability.of(m_inventory.getItem(20)));

        m_inventory.setItemInOffHand(lamp);
        runSeconds(10);
        assertEquals(99, Durability.of(m_inventory.getItemInOffHand()), 0.001);
    }

    @Test
    void aBatteryRefillsALampAndTheGoggles()
    {
        for (String id : List.of("flashlight", "night_vision_goggles"))
        {
            ItemStack item = EquipmentFixture.create(id);
            Durability.lower(item, 80);

            InventoryClickEvent event = recharge(EquipmentFixture.create("battery").asQuantity(3), item);

            assertTrue(event.isCancelled());
            assertEquals(Durability.FULL, Durability.of(m_chest.getItem(0)), id);
            assertEquals(2, m_player.getItemOnCursor().getAmount());
        }
    }

    @Test
    void aFullLampKeepsTheBattery()
    {
        InventoryClickEvent event = recharge(EquipmentFixture.create("battery"), EquipmentFixture.create("flashlight"));

        assertTrue(event.isCancelled());
        assertEquals(1, m_player.getItemOnCursor().getAmount());
    }

    @Test
    void anInkSacIsNotABattery()
    {
        ItemStack lamp = EquipmentFixture.create("flashlight");
        Durability.lower(lamp, 80);

        assertFalse(recharge(ItemStack.of(Material.INK_SAC), lamp).isCancelled());
        assertEquals(20, Durability.of(m_chest.getItem(0)));
    }
}
