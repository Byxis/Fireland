package fr.byxis.fireland.core.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.TestMessages;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class MenuTest
{
    private static final int BUTTON = 4;
    private static final int EMPTY = 5;
    /** The place in the window of {@link #BAG_SLOT}. */
    private static final int PLAYER_INVENTORY = 30;
    private static final int BAG_SLOT = 12;
    private static final int FIRST_OF_HOTBAR = 54;

    private final List<ClickType> m_clicks = new ArrayList<>();
    private final Queue<Runnable> m_nextTick = new ArrayDeque<>();
    private boolean m_hasPack;
    private final MenuListener m_listener = new MenuListener(m_nextTick::add, player -> m_hasPack);
    private ServerMock m_server;
    private PlayerMock m_player;
    private Menu m_menu;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_player = m_server.addPlayer();
        m_menu = new Menu(Component.text("Shop"), 3);
        m_menu.set(BUTTON, new MenuButton(MenuIcon.of(Material.STONE, Component.text("Buy")),
                click -> m_clicks.add(click.type())));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private InventoryClickEvent createClick(int _slot, ClickType _type)
    {
        return new InventoryClickEvent(m_player.getOpenInventory(), InventoryType.SlotType.CONTAINER, _slot, _type,
                InventoryAction.UNKNOWN);
    }

    private InventoryDragEvent drag(Integer... _slots)
    {
        ItemStack stone = ItemStack.of(Material.STONE);
        InventoryDragEvent event = new InventoryDragEvent(m_player.getOpenInventory(), null, stone, false,
                Arrays.stream(_slots).collect(Collectors.toMap(slot -> slot, slot -> stone)));
        m_listener.onDrag(event);
        return event;
    }

    private boolean isEmpty(int _slot)
    {
        ItemStack item = m_player.getInventory().getItem(_slot);
        return item == null || item.isEmpty();
    }

    private InventoryClickEvent click(int _slot, ClickType _type)
    {
        InventoryClickEvent event = createClick(_slot, _type);
        m_listener.onClick(event);
        return event;
    }

    private InventoryClickEvent clickAndWait(int _slot, ClickType _type)
    {
        InventoryClickEvent event = click(_slot, _type);
        while (!m_nextTick.isEmpty())
        {
            m_nextTick.remove().run();
        }
        return event;
    }

    @ParameterizedTest
    @EnumSource(names = {"LEFT", "RIGHT", "SHIFT_LEFT", "SHIFT_RIGHT"})
    void runsTheActionOfTheButton(ClickType _type)
    {
        m_menu.open(m_player);

        assertTrue(clickAndWait(BUTTON, _type).isCancelled());

        assertEquals(List.of(_type), m_clicks);
    }

    @ParameterizedTest
    @EnumSource(names = {"DOUBLE_CLICK", "NUMBER_KEY", "DROP", "CONTROL_DROP", "SWAP_OFFHAND", "MIDDLE"})
    void blocksTheOtherClicksWithoutRunningTheButton(ClickType _type)
    {
        m_menu.open(m_player);

        assertTrue(clickAndWait(BUTTON, _type).isCancelled());

        assertEquals(List.of(), m_clicks);
    }

    @ParameterizedTest
    @EnumSource(names = {"LEFT", "RIGHT", "NUMBER_KEY", "SWAP_OFFHAND", "DROP", "CONTROL_DROP"})
    void letsThePlayerSortTheirOwnInventory(ClickType _type)
    {
        m_menu.open(m_player);

        assertFalse(clickAndWait(PLAYER_INVENTORY, _type).isCancelled());

        assertEquals(List.of(), m_clicks);
    }

    @Test
    void theItemsAnswerFirstAndLeaveTheButtons()
    {
        List<String> answers = new ArrayList<>();
        m_menu.setItems(new MenuItems()
        {
            @Override
            public boolean click(InventoryClickEvent _event)
            {
                answers.add("click " + _event.getRawSlot());
                return _event.getRawSlot() != BUTTON;
            }

            @Override
            public void drag(InventoryDragEvent _event)
            {
                answers.add("drag");
            }

            @Override
            public void close()
            {
                answers.add("close");
            }
        });
        m_menu.open(m_player);
        ItemStack stone = ItemStack.of(Material.STONE);

        assertTrue(clickAndWait(PLAYER_INVENTORY, ClickType.NUMBER_KEY).isCancelled());
        clickAndWait(BUTTON, ClickType.LEFT);
        m_listener.onDrag(new InventoryDragEvent(m_player.getOpenInventory(), null, stone, false, Map.of(EMPTY, stone)));
        m_nextTick.remove().run();
        m_listener.onClose(new InventoryCloseEvent(m_player.getOpenInventory()));

        assertEquals(List.of("click 30", "click " + BUTTON, "drag", "close"), answers);
        assertEquals(List.of(ClickType.LEFT), m_clicks);
    }

    @Test
    void letsThePlayerDropAnItemOutsideTheWindow()
    {
        m_menu.open(m_player);

        assertFalse(clickAndWait(InventoryView.OUTSIDE, ClickType.LEFT).isCancelled());
    }

    @Test
    void blocksAnUnknownClickInTheInventoryOfThePlayer()
    {
        m_menu.open(m_player);

        assertTrue(clickAndWait(PLAYER_INVENTORY, ClickType.UNKNOWN).isCancelled());
    }

    @Test
    void movesAnItemFromTheBagToTheHotbarWithShift()
    {
        m_player.getInventory().setItem(BAG_SLOT, ItemStack.of(Material.DIAMOND, 5));
        m_menu.open(m_player);

        assertTrue(clickAndWait(PLAYER_INVENTORY, ClickType.SHIFT_LEFT).isCancelled());

        assertEquals(ItemStack.of(Material.DIAMOND, 5), m_player.getInventory().getItem(0));
        assertTrue(isEmpty(BAG_SLOT));
        assertFalse(m_menu.getInventory().contains(Material.DIAMOND));
    }

    @Test
    void movesAnItemFromTheHotbarToTheBagWithShift()
    {
        m_player.getInventory().setItem(0, ItemStack.of(Material.DIAMOND, 5));
        m_menu.open(m_player);

        clickAndWait(FIRST_OF_HOTBAR, ClickType.SHIFT_LEFT);

        assertEquals(ItemStack.of(Material.DIAMOND, 5), m_player.getInventory().getItem(9));
        assertTrue(isEmpty(0));
    }

    @Test
    void completesTheStacksBeforeAnEmptySlotWithShift()
    {
        m_player.getInventory().setItem(BAG_SLOT, ItemStack.of(Material.DIAMOND, 5));
        m_player.getInventory().setItem(3, ItemStack.of(Material.DIAMOND, 62));
        m_menu.open(m_player);

        clickAndWait(PLAYER_INVENTORY, ClickType.SHIFT_RIGHT);

        assertEquals(64, m_player.getInventory().getItem(3).getAmount());
        assertEquals(3, m_player.getInventory().getItem(0).getAmount());
        assertTrue(isEmpty(BAG_SLOT));
    }

    @Test
    void leavesWhatDoesNotFitInItsPlaceWithShift()
    {
        for (int slot = 0; slot < 9; slot++)
        {
            m_player.getInventory().setItem(slot, ItemStack.of(Material.STONE, 64));
        }
        m_player.getInventory().setItem(8, ItemStack.of(Material.DIAMOND, 62));
        m_player.getInventory().setItem(BAG_SLOT, ItemStack.of(Material.DIAMOND, 5));
        m_menu.open(m_player);

        clickAndWait(PLAYER_INVENTORY, ClickType.SHIFT_LEFT);

        assertEquals(64, m_player.getInventory().getItem(8).getAmount());
        assertEquals(3, m_player.getInventory().getItem(BAG_SLOT).getAmount());
    }

    @Test
    void movesNothingWithShiftWhenAnotherListenerRefusedTheClick()
    {
        m_player.getInventory().setItem(BAG_SLOT, ItemStack.of(Material.DIAMOND, 5));
        m_menu.open(m_player);
        InventoryClickEvent event = createClick(PLAYER_INVENTORY, ClickType.SHIFT_LEFT);
        event.setCancelled(true);

        m_listener.onClick(event);

        assertTrue(event.isCancelled());
        assertEquals(5, m_player.getInventory().getItem(BAG_SLOT).getAmount());
    }

    @Test
    void gathersAnItemThatNoIconOfTheMenuShows()
    {
        m_menu.open(m_player);
        m_player.setItemOnCursor(ItemStack.of(Material.DIAMOND));

        assertFalse(clickAndWait(PLAYER_INVENTORY, ClickType.DOUBLE_CLICK).isCancelled());
    }

    @Test
    void neverGathersTheIconsOfTheMenu()
    {
        m_menu.open(m_player);
        m_player.setItemOnCursor(ItemStack.of(Material.STONE));

        assertTrue(clickAndWait(PLAYER_INVENTORY, ClickType.DOUBLE_CLICK).isCancelled());
    }

    @Test
    void putsTheHeldItemBackBeforeTheActionOfAButton()
    {
        m_menu.open(m_player);
        m_player.setItemOnCursor(ItemStack.of(Material.DIAMOND, 5));

        clickAndWait(BUTTON, ClickType.LEFT);

        assertEquals(List.of(ClickType.LEFT), m_clicks);
        assertTrue(m_player.getItemOnCursor().isEmpty());
        assertTrue(m_player.getInventory().contains(Material.DIAMOND, 5));
    }

    @Test
    void keepsOnTheCursorWhatDoesNotFitInAFullInventory()
    {
        for (int slot = 0; slot < m_player.getInventory().getSize(); slot++)
        {
            m_player.getInventory().setItem(slot, ItemStack.of(Material.STONE, 64));
        }
        m_menu.open(m_player);
        m_player.setItemOnCursor(ItemStack.of(Material.DIAMOND, 5));

        clickAndWait(BUTTON, ClickType.LEFT);

        assertEquals(ItemStack.of(Material.DIAMOND, 5), m_player.getItemOnCursor());
    }

    @Test
    void ignoresAnEmptySlot()
    {
        m_menu.open(m_player);

        assertTrue(clickAndWait(EMPTY, ClickType.LEFT).isCancelled());

        assertEquals(List.of(), m_clicks);
    }

    @Test
    void blocksADragThatTouchesTheMenu()
    {
        m_menu.open(m_player);

        assertTrue(drag(EMPTY).isCancelled());
        assertTrue(drag(EMPTY, PLAYER_INVENTORY).isCancelled());
    }

    @Test
    void letsThePlayerSpreadAnItemInTheirOwnInventory()
    {
        m_menu.open(m_player);

        assertFalse(drag(PLAYER_INVENTORY, FIRST_OF_HOTBAR).isCancelled());
    }

    @Test
    void leavesAnotherInventoryWithTheSameTitleAlone()
    {
        m_player.openInventory(m_server.createInventory(null, 27, Component.text("Shop")));

        InventoryClickEvent event = clickAndWait(BUTTON, ClickType.LEFT);

        assertFalse(event.isCancelled());
        assertEquals(List.of(), m_clicks);
    }

    /**
     * A chest that holds items.
     */
    private static final class Storage implements MenuStorage
    {
        private final Inventory m_inventory = Bukkit.createInventory(this, 18, Component.text("Bag"));

        @Override
        public Inventory getInventory()
        {
            return m_inventory;
        }
    }

    private Component titleShownFor(InventoryHolder _holder)
    {
        m_player.openInventory(_holder.getInventory());
        InventoryOpenEvent event = new InventoryOpenEvent(m_player.getOpenInventory());
        m_listener.onOpen(event);
        return event.titleOverride();
    }

    @Test
    void drawsThePanelOnlyForAPlayerWithTheResourcePack()
    {
        assertNull(titleShownFor(m_menu));

        m_hasPack = true;

        assertEquals(new MenuPanel(3, List.of()).behind(Component.text("Shop")), titleShownFor(m_menu));
    }

    @Test
    void drawsACaseBehindTheItemsOfAStorage()
    {
        Storage storage = new Storage();
        assertNull(titleShownFor(storage));

        m_hasPack = true;

        assertEquals(new StoragePanel(2).behind(Component.text("Bag")), titleShownFor(storage));
    }

    @Test
    void keepsTheTitleOfAMenuThatDrawsItself()
    {
        m_hasPack = true;

        assertEquals(Component.text("Drawn"), titleShownFor(new Menu(Component.text("Drawn"), 3, title -> title)));
    }

    @Test
    void aCardIsOneButtonWithOneModel()
    {
        ItemStack stone = MenuIcon.of(Material.STONE, Component.empty());
        Menu menu = new Menu(Component.text("Shop"), 3);
        menu.set(BUTTON, new MenuCard(9, 2, 2), new MenuButton(stone, click -> m_clicks.add(click.type()), MenuModel.LOCK));

        assertEquals(stone, menu.getInventory().getItem(BUTTON));
        assertNull(menu.getInventory().getItem(9));
        assertEquals(Map.of(9, MenuModel.EMPTY, 10, MenuModel.LOCK, 18, MenuModel.EMPTY, 19, MenuModel.EMPTY),
                menu.drawnButtons().entrySet().stream()
                        .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().model())));
    }

    @Test
    void refusesASlotOutsideTheMenu()
    {
        MenuButton button = MenuButton.decoration(MenuIcon.of(Material.STONE, Component.empty()));

        assertThrows(IndexOutOfBoundsException.class, () -> m_menu.set(27, button));
    }

    @Test
    void givesEveryMenuTheSameLastRow()
    {
        MenuLayout layout = new MenuLayout(TestMessages.create());

        layout.apply(m_menu, m_player);

        Inventory inventory = m_menu.getInventory();
        for (int slot = 18; slot < 27; slot++)
        {
            assertNotNull(inventory.getItem(slot));
        }
        assertEquals("menu.close", PlainTextComponentSerializer.plainText()
                .serialize(inventory.getItem(26).getItemMeta().displayName()));
    }

    @Test
    void closesTheMenuWithItsButton()
    {
        new MenuLayout(TestMessages.create()).apply(m_menu, m_player);
        m_menu.open(m_player);
        assertInstanceOf(Menu.class, m_player.getOpenInventory().getTopInventory().getHolder());

        clickAndWait(26, ClickType.LEFT);

        assertEquals(List.of(), m_menu.getInventory().getViewers());
    }

    @Test
    void goesBackWithItsButton()
    {
        Menu previous = new Menu(Component.text("Main"), 1);
        new MenuLayout(TestMessages.create()).apply(m_menu, m_player, click -> previous.open(click.player()));
        m_menu.open(m_player);

        clickAndWait(18, ClickType.LEFT);

        assertEquals(previous, m_player.getOpenInventory().getTopInventory().getHolder());
    }

    @Test
    void ignoresASecondClickWhenTheFirstOneClosedTheMenu()
    {
        m_menu.set(EMPTY, new MenuButton(MenuIcon.of(Material.STONE, Component.empty()), click ->
        {
            m_clicks.add(click.type());
            click.player().closeInventory();
        }));
        m_menu.open(m_player);

        click(EMPTY, ClickType.LEFT);
        clickAndWait(EMPTY, ClickType.LEFT);

        assertEquals(List.of(ClickType.LEFT), m_clicks);
    }
}
