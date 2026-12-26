package fr.byxis.fireland.survival.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.items.CustomItem;
import fr.byxis.fireland.items.CustomItemProvider;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class FirearmLimitTest
{
    private static final int FIRST_STORAGE = 9;
    private static final int STORAGE_END = 36;
    private static final int LEFT_HAND = 40;

    private final Queue<Runnable> m_nextTick = new ArrayDeque<>();
    private ItemCatalog m_items;
    private PlayerMock m_player;
    private FirearmLimit m_limit;

    @BeforeEach
    void setUp()
    {
        m_player = MockBukkit.mock().addPlayer();
        m_player.setGameMode(GameMode.SURVIVAL);
        m_items = new ItemCatalog(Map.of("glock_17", ItemCategory.FIREARM, "machete", ItemCategory.MELEE),
                List.of(new CustomItemProvider(Map.of("glock_17", define(Material.IRON_HOE), "machete", define(Material.IRON_SWORD)),
                        Logger.getAnonymousLogger())));
        m_limit = new FirearmLimit(m_items, 3, TestMessages.create(), m_nextTick::add);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static CustomItem define(Material _material)
    {
        return new CustomItem(_material, 0, 1, Component.text("Weapon"), List.of());
    }

    private ItemStack firearm()
    {
        return m_items.create("glock_17", 1).orElseThrow();
    }

    private void receive(int _slot, ItemStack _item)
    {
        ItemStack before = m_player.getInventory().getItem(_slot);
        m_player.getInventory().setItem(_slot, _item);
        m_limit.check(m_player, _slot, before == null ? ItemStack.empty() : before, _item);
        runNextTick();
    }

    private void runNextTick()
    {
        while (!m_nextTick.isEmpty())
        {
            m_nextTick.poll().run();
        }
    }

    private void receiveThree()
    {
        IntStream.range(0, 3).forEach(slot -> receive(slot, firearm()));
    }

    @Test
    void threeFirearmsStay()
    {
        receiveThree();

        assertEquals(firearm(), m_player.getInventory().getItem(2));
        assertNull(m_player.nextMessage());
    }

    @ParameterizedTest
    @ValueSource(ints = {5, LEFT_HAND})
    void theFourthOneGoesToTheInventory(int _slot)
    {
        receiveThree();

        receive(_slot, firearm());

        assertNull(m_player.getInventory().getItem(_slot));
        assertEquals(firearm(), m_player.getInventory().getItem(FIRST_STORAGE));
        assertTrue(m_player.nextMessage().contains("combat.too-many-firearms"));
    }

    @Test
    void aFullInventoryGivesAnotherItemInExchange()
    {
        IntStream.range(FIRST_STORAGE, STORAGE_END).forEach(slot -> m_player.getInventory().setItem(slot, firearm()));
        m_player.getInventory().setItem(20, ItemStack.of(Material.BREAD, 7));
        receiveThree();

        receive(5, firearm());

        assertEquals(ItemStack.of(Material.BREAD, 7), m_player.getInventory().getItem(5));
        assertEquals(firearm(), m_player.getInventory().getItem(20));
    }

    @Test
    void otherWeaponsAndTheInventoryDoNotCount()
    {
        receiveThree();

        receive(3, m_items.create("machete", 1).orElseThrow());
        receive(FIRST_STORAGE, firearm());

        assertEquals(Material.IRON_SWORD, m_player.getInventory().getItem(3).getType());
        assertNull(m_player.nextMessage());
    }

    @Test
    void aShotChangesNothing()
    {
        IntStream.range(0, 4).forEach(slot -> m_player.getInventory().setItem(slot, firearm()));

        receive(0, firearm());

        assertEquals(firearm(), m_player.getInventory().getItem(0));
    }

    @Test
    void theStaffInCreativeHasNoLimit()
    {
        m_player.setGameMode(GameMode.CREATIVE);
        receiveThree();

        receive(5, firearm());

        assertEquals(firearm(), m_player.getInventory().getItem(5));
    }

    @Test
    void whoComesBackWithTooManyKeepsTheFirstOnes()
    {
        IntStream.range(0, 5).forEach(slot -> m_player.getInventory().setItem(slot, firearm()));

        m_limit.onJoin(new PlayerJoinEvent(m_player, Component.empty()));
        runNextTick();

        assertEquals(firearm(), m_player.getInventory().getItem(2));
        assertEquals(firearm(), m_player.getInventory().getItem(FIRST_STORAGE));
        assertEquals(firearm(), m_player.getInventory().getItem(FIRST_STORAGE + 1));
        assertEquals(3, IntStream.range(0, 9).filter(slot -> firearm().equals(m_player.getInventory().getItem(slot))).count());
    }
}
