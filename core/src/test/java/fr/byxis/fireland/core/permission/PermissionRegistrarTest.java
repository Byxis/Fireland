package fr.byxis.fireland.core.permission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.bukkit.permissions.PermissionDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class PermissionRegistrarTest
{
    private static final PermissionNode OPEN = new Node("fireland.shop.open", PermissionDefault.TRUE);
    private static final PermissionNode EDIT = new Node("fireland.shop.edit", PermissionDefault.FALSE);
    private static final PermissionNode HEAL = new Node("fireland.infection.heal.other", PermissionDefault.FALSE);

    private ServerMock m_server;
    private PlayerMock m_player;
    private PermissionRegistrar m_registrar;

    private record Node(String path, PermissionDefault defaultValue) implements PermissionNode
    {
        @Override
        public String description()
        {
            return "A permission of the test";
        }
    }

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_player = m_server.addPlayer();
        m_registrar = new PermissionRegistrar(m_server.getPluginManager());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void give(String _permission)
    {
        m_player.addAttachment(MockBukkit.createMockPlugin(), _permission, true);
    }

    @Test
    void declaresThePermissionsWithTheirDefaultAndDescription()
    {
        m_registrar.register(List.of(OPEN, EDIT));

        assertTrue(m_player.hasPermission("fireland.shop.open"));
        assertFalse(m_player.hasPermission("fireland.shop.edit"));
        assertEquals("A permission of the test",
                m_server.getPluginManager().getPermission("fireland.shop.open").getDescription());
    }

    @Test
    void givesEveryPermissionOfADomainToItsAdmin()
    {
        m_registrar.register(List.of(OPEN, EDIT, HEAL));

        give("fireland.shop.admin");

        assertTrue(m_player.hasPermission("fireland.shop.edit"));
        assertFalse(m_player.hasPermission("fireland.infection.heal.other"));
    }

    @Test
    void givesEveryDomainToTheGeneralAdmin()
    {
        m_registrar.register(List.of(EDIT, HEAL));

        give("fireland.admin");

        assertTrue(m_player.hasPermission("fireland.shop.edit"));
        assertTrue(m_player.hasPermission("fireland.shop.admin"));
        assertTrue(m_player.hasPermission("fireland.infection.heal.other"));
    }

    @Test
    void refusesANameThatDoesNotFollowTheFormat()
    {
        for (String path : List.of("shop.open", "fireland.shop", "fireland.Shop.open", "fireland.shop.*",
                "fireland.shop.admin"))
        {
            List<PermissionNode> nodes = List.of(new Node(path, PermissionDefault.OP));
            assertThrows(IllegalArgumentException.class, () -> m_registrar.register(nodes), path);
        }
    }

    @Test
    void refusesTheSamePermissionTwice()
    {
        assertThrows(IllegalArgumentException.class, () -> m_registrar.register(List.of(OPEN, OPEN)));
    }

    @Test
    void canDeclareThePermissionsAgainAfterAReload()
    {
        m_registrar.register(List.of(OPEN, EDIT));
        m_registrar.unregister();
        assertNull(m_server.getPluginManager().getPermission("fireland.admin"));

        new PermissionRegistrar(m_server.getPluginManager()).register(List.of(OPEN, EDIT));

        assertTrue(m_player.hasPermission("fireland.shop.open"));
    }
}
