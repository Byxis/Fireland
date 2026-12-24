package fr.byxis.fireland.hub.moderation.sheet;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.menu.ResourcePack;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class PlayerListMenuTest
{
    private static final int EMPTY_SLOT = 22;
    private static final int STATE_SLOT = 46;
    private static final int PREVIOUS_SLOT = 48;
    private static final int LEAVE_SLOT = 49;
    private static final int NEXT_SLOT = 50;

    @TempDir
    private Path m_files;
    private SheetServer m_server;
    private PlayerMock m_anna;

    @BeforeEach
    void setUp()
    {
        m_server = new SheetServer(m_files);
        m_anna = m_server.join("Anna");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void click(ClickType _type, int _slot)
    {
        m_anna.simulateInventoryClick(m_anna.getOpenInventory(), _type, _slot);
    }

    @Test
    void showsThePlayersInCombatFirst()
    {
        PlayerMock ben = m_server.join("Ben");
        PlayerMock carl = m_server.join("Carl");
        PlayerMock dora = m_server.join("Dora");
        m_server.fighters().add(dora);

        for (int slot = 0; slot < 3; slot++)
        {
            m_server.list().open(m_anna);
            click(ClickType.LEFT, slot);
        }

        assertEquals(List.of(dora, ben, carl), m_server.watched());
    }

    @Test
    void theResourcePackDrawsAFighterInEachRow()
    {
        for (int player = 0; player < 45; player++)
        {
            m_server.fighters().add(m_server.join("Player" + player));
        }

        m_server.list().open(m_anna);

        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
    }

    @Test
    void aLeftClickGoesToThePlayerAndARightClickOpensTheSheet()
    {
        PlayerMock ben = m_server.join("Ben");
        m_server.list().open(m_anna);
        click(ClickType.LEFT, 0);
        assertEquals(List.of(ben), m_server.watched());

        m_server.list().open(m_anna);
        click(ClickType.RIGHT, 0);
        assertEquals(Material.GOLDEN_APPLE, SheetServer.shown(m_anna, STATE_SLOT));
    }

    @Test
    void theSheetGoesBackToTheList()
    {
        m_server.join("Ben");
        m_server.list().open(m_anna);
        click(ClickType.RIGHT, 0);

        click(ClickType.LEFT, 45);

        assertEquals(Material.PLAYER_HEAD, SheetServer.shown(m_anna, 0));
    }

    @Test
    void splitsTheListIntoPages()
    {
        for (int player = 0; player < 46; player++)
        {
            m_server.join("Player" + player);
        }
        m_server.list().open(m_anna);
        assertEquals(Material.PLAYER_HEAD, SheetServer.shown(m_anna, 44));

        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));

        click(ClickType.LEFT, NEXT_SLOT);
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
        assertEquals(Material.PLAYER_HEAD, SheetServer.shown(m_anna, 0));
        assertEquals(Material.AIR, SheetServer.shown(m_anna, 1));

        click(ClickType.LEFT, PREVIOUS_SLOT);
        assertEquals(Material.PLAYER_HEAD, SheetServer.shown(m_anna, 44));
    }

    @Test
    void tellsThatNobodyElseIsConnected()
    {
        m_server.list().open(m_anna);

        assertEquals(Material.BARRIER, SheetServer.shown(m_anna, EMPTY_SLOT));
    }

    @Test
    void endsTheMode()
    {
        m_server.list().open(m_anna);

        click(ClickType.LEFT, LEAVE_SLOT);

        assertEquals(List.of(m_anna), m_server.left());
    }
}
