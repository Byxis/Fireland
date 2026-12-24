package fr.byxis.fireland.survival.equipment;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.TestMessages;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class CompassListenerTest
{
    private PlayerMock m_player;
    private PlayerMock m_teammate;
    private PlayerMock m_stranger;
    private CompassListener m_listener;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        m_player = server.addPlayer();
        m_teammate = server.addPlayer();
        m_stranger = server.addPlayer();
        m_listener = new CompassListener(EquipmentFixture.catalog(), EquipmentFixture.SETTINGS.compassDelay(),
                player -> List.of(m_teammate), TestMessages.create());
        m_player.getInventory().setItemInMainHand(EquipmentFixture.create("compass"));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void tellsThePositionToThePlayerAndTheirFaction()
    {
        m_listener.onUse(EquipmentFixture.rightClick(m_player));

        assertTrue(m_player.nextMessage().contains("equipment.compass-own-position"));
        assertTrue(m_teammate.nextMessage().contains("equipment.compass-position"));
        assertNull(m_stranger.nextMessage());
    }

    @Test
    void waitsTenSecondsBetweenTwoUses()
    {
        m_listener.onUse(EquipmentFixture.rightClick(m_player));
        assertNotNull(m_player.nextMessage());

        m_listener.onUse(EquipmentFixture.rightClick(m_player));
        assertNull(m_player.nextMessage());

        m_player.setCooldown(Material.COMPASS, 0);
        m_listener.onUse(EquipmentFixture.rightClick(m_player));
        assertNotNull(m_player.nextMessage());
    }

    @Test
    void aSpectatorUsesNothing()
    {
        m_player.setGameMode(GameMode.SPECTATOR);

        m_listener.onUse(EquipmentFixture.rightClick(m_player));

        assertNull(m_teammate.nextMessage());
    }

    @Test
    void ignoresAnOrdinaryCompass()
    {
        m_player.getInventory().setItemInMainHand(ItemStack.of(Material.COMPASS));

        m_listener.onUse(EquipmentFixture.rightClick(m_player));

        assertNull(m_player.nextMessage());
    }
}
