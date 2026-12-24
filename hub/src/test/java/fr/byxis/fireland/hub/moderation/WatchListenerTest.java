package fr.byxis.fireland.hub.moderation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.destroystokyo.paper.event.player.PlayerStartSpectatingEntityEvent;
import com.destroystokyo.paper.event.player.PlayerStopSpectatingEntityEvent;
import fr.byxis.fireland.core.message.TestMessages;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class WatchListenerTest
{
    private final List<Player> m_sheets = new ArrayList<>();
    private StaffModeServer m_server;
    private Watches m_watches;
    private WatchListener m_listener;
    private PlayerMock m_anna;
    private PlayerMock m_ben;

    @BeforeEach
    void setUp()
    {
        m_server = new StaffModeServer();
        m_watches = new Watches(m_server.mode(), (viewer, target) -> true, TestMessages.create());
        m_listener = new WatchListener(m_server.mode(), m_watches, (viewer, target) -> m_sheets.add(target));
        m_anna = m_server.joinStaff("Anna");
        m_ben = m_server.join("Ben");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void start(Entity _target)
    {
        m_listener.onStart(new PlayerStartSpectatingEntityEvent(m_anna, m_anna, _target));
    }

    private void stop()
    {
        m_listener.onStop(new PlayerStopSpectatingEntityEvent(m_anna, m_ben));
    }

    @Test
    void remembersThePlayerThatAModeratorClicks()
    {
        m_server.mode().enter(m_anna);

        start(m_ben);

        assertEquals(m_ben.getUniqueId(), m_watches.targetOf(m_anna));
    }

    @Test
    void ignoresASpectatorOutsideTheMode()
    {
        start(m_ben);

        assertNull(m_watches.targetOf(m_anna));
    }

    @Test
    void forgetsThePlayerWhenTheModeratorWatchesACreature()
    {
        m_server.mode().enter(m_anna);
        start(m_ben);

        start(m_anna.getWorld().spawnEntity(m_anna.getLocation(), EntityType.ZOMBIE));

        assertNull(m_watches.targetOf(m_anna));
    }

    @Test
    void onlySneakingStopsTheWatch()
    {
        m_server.mode().enter(m_anna);
        start(m_ben);

        stop();
        assertEquals(m_ben.getUniqueId(), m_watches.targetOf(m_anna));

        m_anna.setSneaking(true);
        stop();
        assertNull(m_watches.targetOf(m_anna));
    }

    @Test
    void aRightClickOpensTheSheetOnce()
    {
        m_server.mode().enter(m_anna);

        m_listener.onClick(new PlayerInteractEntityEvent(m_anna, m_ben, EquipmentSlot.HAND));
        m_listener.onClick(new PlayerInteractEntityEvent(m_anna, m_ben, EquipmentSlot.OFF_HAND));
        m_listener.onClick(new PlayerInteractEntityEvent(m_ben, m_anna, EquipmentSlot.HAND));

        assertEquals(List.of(m_ben), m_sheets);
    }
}
