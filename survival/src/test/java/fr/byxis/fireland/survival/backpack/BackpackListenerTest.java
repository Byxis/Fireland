package fr.byxis.fireland.survival.backpack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Item;
import org.bukkit.event.Event;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.ItemMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BackpackListenerTest
{
    private static final int CHEST_SIZE = 27;
    private static final int KEY = 3;

    private BackpackServer m_server;
    private PlayerMock m_player;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new BackpackServer();
        m_player = m_server.join(BackpackServer.LIGHT);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private ItemStack filled()
    {
        ItemStack backpack = m_server.create(BackpackServer.LIGHT);
        BackpackItem.open(backpack, m_player.getUniqueId());
        return backpack;
    }

    private boolean isRefused(int _slot, ClickType _click, InventoryAction _action, int _key)
    {
        InventoryClickEvent event = new InventoryClickEvent(m_player.getOpenInventory(), InventoryType.SlotType.CONTAINER,
                _slot, _click, _action, _key);
        m_server.get().getPluginManager().callEvent(event);
        return event.isCancelled();
    }

    private boolean isPlaceRefused(ItemStack _cursor, int _slot)
    {
        m_player.setItemOnCursor(_cursor);
        boolean isRefused = isRefused(_slot, ClickType.LEFT, InventoryAction.PLACE_ALL, -1);
        m_player.setItemOnCursor(null);
        return isRefused;
    }

    private boolean isDragRefused(ItemStack _cursor, int _slot)
    {
        InventoryDragEvent event = new InventoryDragEvent(m_player.getOpenInventory(), null, _cursor, false,
                Map.of(_slot, _cursor));
        m_server.get().getPluginManager().callEvent(event);
        return event.isCancelled();
    }

    private void damage(Item _dropped, double _amount)
    {
        m_server.get().getPluginManager().callEvent(new EntityDamageEvent(_dropped, EntityDamageEvent.DamageCause.LAVA,
                DamageSource.builder(DamageType.LAVA).build(), _amount));
    }

    private void openChest()
    {
        m_player.openInventory(m_server.get().createInventory(null, CHEST_SIZE));
    }

    private int slotBelow(int _slot)
    {
        InventoryView view = m_player.getOpenInventory();
        return IntStream.range(view.getTopInventory().getSize(), view.countSlots())
                .filter(raw -> Objects.equals(view.getItem(raw), m_player.getInventory().getItem(_slot)))
                .findFirst().orElseThrow();
    }

    @Test
    void aFilledBackpackDoesNotGoInAChest()
    {
        openChest();
        m_player.getInventory().setItem(KEY, filled());
        m_player.getInventory().setItemInOffHand(filled());

        assertTrue(isPlaceRefused(filled(), 0));
        assertTrue(m_player.nextMessage().contains("backpack.filled"));
        assertTrue(isDragRefused(filled(), 0));
        assertTrue(isRefused(slotBelow(KEY), ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY, -1));
        assertTrue(isRefused(0, ClickType.NUMBER_KEY, InventoryAction.HOTBAR_SWAP, KEY));
        assertTrue(isRefused(0, ClickType.SWAP_OFFHAND, InventoryAction.HOTBAR_SWAP, -1));
    }

    @Test
    void aFilledBackpackMovesInTheInventoryAndLeavesAChest()
    {
        openChest();
        assertFalse(isPlaceRefused(filled(), slotBelow(KEY)));
        assertFalse(isDragRefused(filled(), slotBelow(KEY)));
        m_player.getOpenInventory().getTopInventory().setItem(0, filled());
        assertFalse(isRefused(0, ClickType.LEFT, InventoryAction.PICKUP_ALL, -1));
        assertFalse(isRefused(0, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY, -1));
    }

    @Test
    void anEmptyBackpackGoesInAChest()
    {
        openChest();

        assertFalse(isPlaceRefused(m_server.create(BackpackServer.LIGHT), 0));
    }

    @Test
    void aFilledBackpackGoesInAChestOfABunker()
    {
        m_server.openBunkerChest(m_player);

        assertFalse(isPlaceRefused(filled(), 0));
    }

    @Test
    void aBackpackNeverGoesInAnother()
    {
        m_server.open(m_player);

        assertTrue(isPlaceRefused(m_server.create(BackpackServer.POUCH), 0));
        assertTrue(m_player.nextMessage().contains("backpack.inside-another"));
        assertFalse(isPlaceRefused(ItemStack.of(Material.STONE), 0));
    }

    @Test
    void aBeltOnlyAcceptsAmmunition()
    {
        m_player = m_server.join(BackpackServer.POUCH);
        m_server.open(m_player);

        assertFalse(isPlaceRefused(m_server.create(BackpackServer.AMMUNITION), 2));
        assertFalse(isDragRefused(m_server.create(BackpackServer.AMMUNITION), 2));
        assertTrue(isPlaceRefused(ItemStack.of(Material.WHEAT_SEEDS), 2));
        assertTrue(m_player.nextMessage().contains("backpack.ammunition-only"));
        assertTrue(isDragRefused(ItemStack.of(Material.BREAD), 2));
        assertTrue(isPlaceRefused(m_server.create(BackpackServer.LIGHT), 2));
        assertTrue(m_player.nextMessage().contains("backpack.ammunition-only"));
        assertTrue(m_player.nextMessage().contains("backpack.inside-another"));
    }

    @Test
    void noKeyPutsAnythingElseInABelt()
    {
        m_player = m_server.join(BackpackServer.POUCH);
        m_player.getInventory().setItem(KEY, ItemStack.of(Material.BREAD));
        m_player.getInventory().setItemInOffHand(ItemStack.of(Material.BREAD));
        m_server.open(m_player);

        assertTrue(isRefused(slotBelow(KEY), ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY, -1));
        assertTrue(isRefused(2, ClickType.NUMBER_KEY, InventoryAction.HOTBAR_SWAP, KEY));
        assertTrue(isRefused(2, ClickType.SWAP_OFFHAND, InventoryAction.HOTBAR_SWAP, -1));
    }

    @Test
    void whatABeltAlreadyHoldsCanLeaveIt()
    {
        m_player = m_server.join(BackpackServer.POUCH);
        m_server.open(m_player).setItem(2, ItemStack.of(Material.BREAD));

        assertFalse(isRefused(2, ClickType.LEFT, InventoryAction.PICKUP_ALL, -1));
        assertFalse(isRefused(2, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY, -1));
        assertFalse(isRefused(2, ClickType.NUMBER_KEY, InventoryAction.HOTBAR_SWAP, KEY));
    }

    @Test
    void theOpenBackpackDoesNotMove()
    {
        m_player.getInventory().setItem(KEY, m_player.getInventory().getItemInMainHand());
        m_player.getInventory().setItemInMainHand(null);
        m_player.getInventory().setHeldItemSlot(KEY);
        m_server.open(m_player);

        assertTrue(isRefused(slotBelow(KEY), ClickType.LEFT, InventoryAction.PICKUP_ALL, -1));
        assertTrue(isRefused(slotBelow(KEY), ClickType.DROP, InventoryAction.DROP_ONE_SLOT, -1));
        assertTrue(isRefused(slotBelow(20), ClickType.NUMBER_KEY, InventoryAction.HOTBAR_SWAP, KEY));
    }

    @Test
    void theBorderDoesNotMove()
    {
        PlayerMock owner = m_server.join(BackpackServer.POUCH);
        m_player = owner;
        m_server.open(owner);

        assertTrue(isRefused(0, ClickType.LEFT, InventoryAction.PICKUP_ALL, -1));
        assertTrue(isRefused(8, ClickType.LEFT, InventoryAction.PICKUP_ALL, -1));
        assertFalse(isRefused(2, ClickType.LEFT, InventoryAction.PICKUP_ALL, -1));
    }

    @Test
    void theStaffOnlyLooks()
    {
        m_server.open(m_player).setItem(0, ItemStack.of(Material.STONE));
        ItemStack backpack = m_player.getInventory().getItemInMainHand();
        m_player = m_server.get().addPlayer();
        m_server.backpacks().inspect(m_player, backpack);

        assertTrue(isRefused(0, ClickType.LEFT, InventoryAction.PICKUP_ALL, -1));
        assertTrue(isDragRefused(ItemStack.of(Material.DIRT), 1));
        assertTrue(isRefused(slotBelow(5), ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY, -1));
    }

    @Test
    void aSpectatorDoesNotOpenTheirBackpack()
    {
        m_player.setGameMode(GameMode.SPECTATOR);

        m_server.click(m_player, EquipmentSlot.HAND);

        assertTrue(BackpackItem.number(m_player.getInventory().getItemInMainHand()).isEmpty());
    }

    @Test
    void neverBehavesAsAVanillaBundle()
    {
        openChest();
        m_player.getOpenInventory().getTopInventory().setItem(0, m_server.create(BackpackServer.LIGHT));

        assertTrue(isRefused(0, ClickType.LEFT, InventoryAction.PICKUP_ALL_INTO_BUNDLE, -1));
        assertEquals(Event.Result.DENY, m_server.click(m_player, EquipmentSlot.HAND).useItemInHand());
    }

    @Test
    void hidesThePreviewOnlyWhenItIsDestroyed()
    {
        ItemStack backpack = filled();
        BackpackItem.close(backpack, List.of(ItemStack.of(Material.DIAMOND)), 9);
        Item dropped = new ItemMock(m_server.get(), UUID.randomUUID(), backpack)
        {
            @Override
            public int getHealth()
            {
                return 5;
            }
        };

        damage(dropped, 4);
        assertTrue(((BundleMeta) dropped.getItemStack().getItemMeta()).hasItems());

        damage(dropped, 4.5);
        assertFalse(((BundleMeta) dropped.getItemStack().getItemMeta()).hasItems());
        assertTrue(BackpackItem.isFilled(dropped.getItemStack()));
    }

    @Test
    void anOrdinaryBundleIsNotABackpack()
    {
        openChest();
        m_player.getInventory().setItemInMainHand(ItemStack.of(Material.BUNDLE));

        assertFalse(isPlaceRefused(ItemStack.of(Material.BUNDLE), 0));
        assertNotEquals(Event.Result.DENY, m_server.click(m_player, EquipmentSlot.HAND).useItemInHand());
        assertEquals(0, m_server.backpacks().findCarried(m_player).size());
    }
}
