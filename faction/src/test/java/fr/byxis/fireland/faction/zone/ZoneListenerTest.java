package fr.byxis.fireland.faction.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.faction.event.FactionDisbandedEvent;
import fr.byxis.fireland.faction.menu.FactionMenu;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ZoneListenerTest
{
    @TempDir
    private Path m_folder;

    private ZoneServer m_server;
    private PlayerMock m_wolf;
    private FactionMenu m_menu;
    private ZoneListener m_listener;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new ZoneServer(m_folder);
        m_wolf = m_server.lead("Anna", "Loups");
        m_menu = new FactionMenu(m_server.factions().factions(), m_server.factions().rules(),
                m_server.factions().actions(), m_server.factions().texts());
        m_listener = new ZoneListener(m_server.file(), m_server.zones(), m_server.factions().factions(), m_menu,
                m_server.messages());
        m_server.own(m_wolf);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void theMastOpensTheMenuOfTheOwner()
    {
        PlayerMock bear = m_server.lead("Ben", "Ours");
        Block mast = m_server.center().getBlock().getRelative(0, 2, 0);
        mast.setType(Material.OAK_FENCE);
        click(bear, mast);
        assertFalse(EconomyServer.hasMenu(bear));
        click(m_wolf, m_server.center().getBlock());
        assertFalse(EconomyServer.hasMenu(m_wolf));
        click(m_wolf, mast);
        assertTrue(EconomyServer.hasMenu(m_wolf));
    }

    @Test
    void theZonesOfADisbandedFactionAreFree()
    {
        m_listener.onDisband(new FactionDisbandedEvent(m_server.factions().factionOf(m_wolf)));
        assertEquals(Optional.empty(), m_server.zones().ownerOf(ZoneServer.HARBOR));
    }

    @Test
    void everyoneLearnsThatAZoneIsCaptured()
    {
        PlayerMock stranger = m_server.join("Carl");
        EconomyServer.read(stranger);
        m_listener.onCapture(m_server.factions().events(ZoneCapturedEvent.class).getFirst());
        assertEquals(List.of("zone.captured"), EconomyServer.read(stranger));
    }

    private void click(PlayerMock _player, Block _block)
    {
        m_listener.onClick(new PlayerInteractEvent(_player, Action.RIGHT_CLICK_BLOCK, null, _block, BlockFace.NORTH,
                EquipmentSlot.HAND));
    }
}
