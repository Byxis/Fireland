package fr.byxis.fireland.hub.moderation;

import static fr.byxis.fireland.hub.moderation.StaffModeServer.assertReads;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class StaffModeTest
{
    private StaffModeServer m_server;
    private StaffMode m_mode;
    private PlayerMock m_moderator;

    @BeforeEach
    void setUp()
    {
        m_server = new StaffModeServer();
        m_mode = m_server.mode();
        m_moderator = m_server.joinStaff("Anna");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void moveAway()
    {
        m_moderator.setLocation(m_moderator.getLocation().add(300, 40, 0));
    }

    private void enterAndMoveAway()
    {
        m_mode.enter(m_moderator);
        moveAway();
        assertReads(m_moderator, "staff.mode.entered");
    }

    @Test
    void aModeratorIsASpectatorWithTheirInventory()
    {
        ItemStack bread = new ItemStack(Material.BREAD, 3);
        m_moderator.getInventory().setItem(5, bread);

        m_mode.enter(m_moderator);

        assertTrue(m_mode.isInside(m_moderator.getUniqueId()));
        assertEquals(1, m_mode.count());
        assertEquals(GameMode.SPECTATOR, m_moderator.getGameMode());
        assertEquals(bread, m_moderator.getInventory().getItem(5));
        assertEquals(List.of(m_moderator), m_server.interrupted());
        assertReads(m_moderator, "staff.mode.entered");
    }

    @Test
    void leavingBringsBackTheModerator()
    {
        Location place = m_moderator.getLocation();
        enterAndMoveAway();

        m_mode.leave(m_moderator);

        assertEquals(place, m_moderator.getLocation());
        assertEquals(GameMode.SURVIVAL, m_moderator.getGameMode());
        assertFalse(m_moderator.getAllowFlight());
        assertFalse(m_mode.isInside(m_moderator.getUniqueId()));
        assertReads(m_moderator, "staff.mode.left");
    }

    @Test
    void theFlightAndTheGameModeAreKept()
    {
        m_moderator.setGameMode(GameMode.CREATIVE);
        m_moderator.setAllowFlight(true);
        m_moderator.setFlying(true);
        enterAndMoveAway();

        m_mode.leave(m_moderator);

        assertEquals(GameMode.CREATIVE, m_moderator.getGameMode());
        assertTrue(m_moderator.isFlying());
    }

    @Test
    void theRightToFlyIsKeptOnTheGround()
    {
        m_moderator.setAllowFlight(true);
        enterAndMoveAway();

        m_mode.leave(m_moderator);

        assertTrue(m_moderator.getAllowFlight());
        assertFalse(m_moderator.isFlying());
    }

    @Test
    void enteringTwiceAndLeavingOutsideAreRefused()
    {
        m_mode.leave(m_moderator);
        assertReads(m_moderator, "staff.mode.outside");

        Location place = m_moderator.getLocation();
        enterAndMoveAway();
        m_mode.enter(m_moderator);
        assertReads(m_moderator, "staff.mode.already");

        m_mode.leave(m_moderator);
        assertEquals(place, m_moderator.getLocation());
    }

    @Test
    void aDeadModeratorMustRespawnFirst()
    {
        m_moderator.setHealth(0);

        m_mode.enter(m_moderator);

        assertFalse(m_mode.isInside(m_moderator.getUniqueId()));
        assertReads(m_moderator, "staff.mode.dead");
    }

    @Test
    void aNestOrABunkerIsLeftByItsExit()
    {
        World nests = m_server.get().addSimpleWorld("nests");
        Location exit = m_moderator.getLocation().add(500, 0, 0);
        Location inside = new Location(nests, 1, 70, 1);
        m_moderator.setLocation(inside);
        m_server.setExit(exit);

        m_mode.enter(m_moderator);
        assertEquals(inside, m_moderator.getLocation());
        m_mode.leave(m_moderator);

        assertEquals(exit, m_moderator.getLocation());
    }

    @Test
    void aPlaceWhoseWorldIsGoneBecomesTheRespawnPoint()
    {
        WorldMock removed = m_server.get().addSimpleWorld("removed");
        m_server.setExit(new Location(removed, 0, 70, 0));
        enterAndMoveAway();
        m_server.get().removeWorld(removed);

        m_mode.leave(m_moderator);

        assertEquals(m_server.respawn(), m_moderator.getLocation());
        assertEquals(GameMode.SURVIVAL, m_moderator.getGameMode());
        assertReads(m_moderator, "staff.mode.place-lost");
    }

    @Test
    void anUnreadablePlaceBecomesTheRespawnPoint()
    {
        m_moderator.setGameMode(GameMode.CREATIVE);
        enterAndMoveAway();
        m_moderator.getPersistentDataContainer().set(new NamespacedKey(m_server.plugin(), "staff-mode"),
                PersistentDataType.TAG_CONTAINER,
                m_moderator.getPersistentDataContainer().getAdapterContext().newPersistentDataContainer());

        m_mode.leave(m_moderator);

        assertEquals(m_server.respawn(), m_moderator.getLocation());
        assertEquals(GameMode.SURVIVAL, m_moderator.getGameMode());
    }

    @Test
    void theModeGoesOnWhenTheGameRefusesTheWayBack()
    {
        enterAndMoveAway();
        Listener wall = new Listener()
        {
            @EventHandler
            void onTeleport(PlayerTeleportEvent _event)
            {
                _event.setCancelled(true);
            }
        };
        m_server.get().getPluginManager().registerEvents(wall, m_server.plugin());

        m_mode.leave(m_moderator);

        assertTrue(m_mode.isInside(m_moderator.getUniqueId()));
        assertEquals(GameMode.SPECTATOR, m_moderator.getGameMode());
        assertReads(m_moderator, "staff.mode.stuck");
    }

    @Test
    void nothingIsKeptWhenAnotherPluginRefusesTheGameMode()
    {
        PlayerMock player = m_server.join("Ben");
        m_server.get().getPluginManager().registerEvents(new Listener()
        {
            @EventHandler
            void onChange(PlayerGameModeChangeEvent _event)
            {
                _event.setCancelled(true);
            }
        }, m_server.plugin());

        m_mode.enter(m_moderator);

        assertFalse(m_mode.isInside(m_moderator.getUniqueId()));
        assertTrue(player.canSee(m_moderator));
        assertReads(m_moderator, "staff.mode.refused");
        moveAway();
        Location place = m_moderator.getLocation();
        m_mode.join(m_moderator);
        assertEquals(place, m_moderator.getLocation());
    }

    @Test
    void aReconnectionEndsTheMode()
    {
        Location place = m_moderator.getLocation();
        PlayerMock player = m_server.join("Ben");
        enterAndMoveAway();

        m_moderator.disconnect();
        assertFalse(m_mode.isInside(m_moderator.getUniqueId()));
        assertFalse(player.canSee(m_moderator));
        m_moderator.reconnect();

        assertEquals(place, m_moderator.getLocation());
        assertEquals(GameMode.SURVIVAL, m_moderator.getGameMode());
        assertTrue(player.canSee(m_moderator));
        assertEquals(0, m_mode.count());
    }

    @Test
    void onlyTheStaffSeesAModerator()
    {
        PlayerMock player = m_server.join("Ben");
        PlayerMock colleague = m_server.joinStaff("Carl");

        m_mode.enter(m_moderator);

        assertFalse(player.canSee(m_moderator));
        assertTrue(colleague.canSee(m_moderator));
        assertTrue(m_moderator.canSee(player));
        assertFalse(m_server.join("Dora").canSee(m_moderator));

        m_mode.leave(m_moderator);
        assertTrue(player.canSee(m_moderator));
    }

    @Test
    void thePermissionDecidesWhoSeesAModerator()
    {
        PlayerMock player = m_server.join("Ben");
        m_mode.enter(m_moderator);

        m_server.allow(player, true);
        m_mode.run();
        assertTrue(player.canSee(m_moderator));

        m_server.allow(player, false);
        m_mode.run();
        assertFalse(player.canSee(m_moderator));
    }

    @Test
    void aModeratorWithoutThePermissionLeavesTheMode()
    {
        Location place = m_moderator.getLocation();
        enterAndMoveAway();
        m_mode.run();
        assertTrue(m_mode.isInside(m_moderator.getUniqueId()));

        m_server.allow(m_moderator, false);
        m_mode.run();

        assertFalse(m_mode.isInside(m_moderator.getUniqueId()));
        assertEquals(place, m_moderator.getLocation());
    }
}
