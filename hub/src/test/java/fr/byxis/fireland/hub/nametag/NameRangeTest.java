package fr.byxis.fireland.hub.nametag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class NameRangeTest
{
    private ServerMock m_server;
    private World m_world;
    private PlayerMock m_anna;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_world = m_server.addSimpleWorld("world");
        m_anna = at("Anna", m_world, 0);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void findsTheOtherPlayersWithinReach()
    {
        at("Near", m_world, 4);
        at("Far", m_world, 4.1);
        at("Elsewhere", m_server.addSimpleWorld("other"), 1);

        assertEquals(Set.of("Near"), new NameRange(4).around(m_anna));
    }

    @Test
    void readsTheDistanceFromTheFile()
    {
        YamlConfiguration file = new YamlConfiguration();
        file.set("names.visible-within-blocks", 6);

        assertEquals(new NameRange(6), NameRange.from(file));
        assertThrows(IllegalStateException.class, () -> NameRange.from(new YamlConfiguration()));
    }

    private PlayerMock at(String _name, World _world, double _x)
    {
        PlayerMock player = m_server.addPlayer(_name);
        player.teleport(new Location(_world, _x, 64, 0));
        return player;
    }
}
