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
    private static final int PLAYER_INVENTORY = 30;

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

    private InventoryClickEvent click(int _slot, ClickType _type)
    {
        InventoryView view = m_player.getOpenInventory();
        InventoryClickEvent event = new InventoryClickEvent(view, InventoryType.SlotType.CONTAINER, _slot, _type,
                InventoryAction.UNKNOWN);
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
    @EnumSource(ClickType.class)
    void neverMovesAnItemFromTheInventoryOfThePlayer(ClickType _type)
    {
        m_menu.open(m_player);

        assertTrue(clickAndWait(PLAYER_INVENTORY, _type).isCancelled());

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
    void ignoresAnEmptySlotAndAClickOutside()
    {
        m_menu.open(m_player);

        assertTrue(clickAndWait(EMPTY, ClickType.LEFT).isCancelled());
        assertTrue(clickAndWait(InventoryView.OUTSIDE, ClickType.LEFT).isCancelled());

        assertEquals(List.of(), m_clicks);
    }

    @Test
    void blocksADrag()
    {
        m_menu.open(m_player);
        ItemStack stone = ItemStack.of(Material.STONE);
        InventoryDragEvent event = new InventoryDragEvent(m_player.getOpenInventory(), null, stone, false,
                Map.of(EMPTY, stone));

        m_listener.onDrag(event);

        assertTrue(event.isCancelled());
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
