package fr.byxis.fireland.survival.vitals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import fr.byxis.fireland.core.message.TestMessages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Zombie;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class HealthListenerTest
{
    private ServerMock m_server;
    private PlayerMock m_anna;
    private PlayerMock m_boris;
    private HealthListener m_listener;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_anna = m_server.addPlayer("Anna");
        m_boris = m_server.addPlayer("Boris");
        YamlConfiguration texts = new YamlConfiguration();
        texts.set("vitals.health", "<player>: <health>");
        m_listener = new HealthListener(TestMessages.create(texts));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private Component click(Entity _target, EquipmentSlot _hand)
    {
        m_listener.onClick(new PlayerInteractEntityEvent(m_anna, _target, _hand));
        return m_anna.nextActionBar();
    }

    @Test
    void showsTheRoundedHealth()
    {
        m_boris.setHealth(12.6);

        assertEquals("Boris: 13", PlainTextComponentSerializer.plainText().serialize(click(m_boris, EquipmentSlot.HAND)));
        assertNull(m_boris.nextActionBar());
    }

    @Test
    void answersOnceForTheTwoHands()
    {
        assertNull(click(m_boris, EquipmentSlot.OFF_HAND));
    }

    @Test
    void ignoresACharacterMadeByAnotherPlugin()
    {
        m_boris.disconnect();

        assertNull(click(m_boris, EquipmentSlot.HAND));
    }

    @Test
    void ignoresAMonster()
    {
        assertNull(click(m_server.addSimpleWorld("map").spawn(m_anna.getLocation(), Zombie.class),
                EquipmentSlot.HAND));
    }
}
