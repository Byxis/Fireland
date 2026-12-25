package fr.byxis.fireland.core.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.TestMessages;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class MenuPagesTest
{
    private static final int PREVIOUS = 12;
    private static final int NEXT = 14;

    private final MenuListener m_listener = new MenuListener(Runnable::run, player -> false);
    private final List<Integer> m_opened = new ArrayList<>();
    private PlayerMock m_player;
    private MenuPages m_pages;

    @BeforeEach
    void setUp()
    {
        m_player = MockBukkit.mock().addPlayer();
        m_pages = new MenuPages(TestMessages.create(), 2);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private Menu open(MenuPages _pages, int _page, boolean _hasNext)
    {
        Menu menu = new Menu(Component.text("List"), 2);
        _pages.addArrows(menu, m_player, _page, _hasNext, (reader, page) -> m_opened.add(page));
        menu.open(m_player);
        return menu;
    }

    private void click(int _slot)
    {
        m_listener.onClick(new InventoryClickEvent(m_player.getOpenInventory(), InventoryType.SlotType.CONTAINER, _slot,
                ClickType.LEFT, InventoryAction.UNKNOWN));
    }

    @Test
    void cutsTheList()
    {
        List<String> all = List.of("a", "b", "c");

        assertEquals(List.of("a", "b"), m_pages.shown(all, 0));
        assertEquals(List.of("c"), m_pages.shown(all, 1));
        assertEquals(List.of(), m_pages.shown(all, 2));
    }

    @Test
    void aFullLastPageHasNoNextOne()
    {
        assertTrue(m_pages.hasNext(3, 0));
        assertFalse(m_pages.hasNext(2, 0));
        assertFalse(m_pages.hasNext(4, 1));
    }

    @Test
    void theArrowsOpenThePagesAround()
    {
        open(m_pages, 1, true);

        click(PREVIOUS);
        click(NEXT);

        assertEquals(List.of(0, 2), m_opened);
    }

    @Test
    void aSinglePageHasNoArrow()
    {
        Menu menu = open(m_pages, 0, false);

        assertNull(menu.getInventory().getItem(PREVIOUS));
        assertNull(menu.getInventory().getItem(NEXT));
    }

    @Test
    void theArrowsCanBeElsewhere()
    {
        open(new MenuPages(TestMessages.create(), 2, 6, 7), 1, true);

        click(15);
        click(16);

        assertEquals(List.of(0, 2), m_opened);
    }
}
