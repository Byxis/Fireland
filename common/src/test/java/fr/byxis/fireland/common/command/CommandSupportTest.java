package fr.byxis.fireland.common.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.permission.PermissionNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Proxy;
import java.util.Locale;
import org.bukkit.command.CommandSender;
import org.bukkit.permissions.PermissionDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class CommandSupportTest
{
    private ServerMock m_server;
    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_player = m_server.addPlayer("Player");
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static CommandSourceStack source(CommandSender _sender)
    {
        return (CommandSourceStack) Proxy.newProxyInstance(CommandSupportTest.class.getClassLoader(),
                new Class<?>[] {CommandSourceStack.class}, (proxy, method, arguments) -> _sender);
    }

    private boolean isAllowed(PermissionNode... _permissions)
    {
        return CommandSupport.requires(_permissions).test(source(m_player));
    }

    @Test
    void allowsACommandWithAnyOfItsPermissions()
    {
        m_player.addAttachment(MockBukkit.createMockPlugin(), Node.SEE.path(), true);

        assertTrue(isAllowed(Node.SEE, Node.CHANGE));
        assertFalse(isAllowed(Node.CHANGE));
        assertFalse(isAllowed());
    }

    @Test
    void signsAChangeWithThePlayerButNotWithTheConsole()
    {
        assertEquals(m_player.getUniqueId(), CommandSupport.author(m_player));
        assertNull(CommandSupport.author(m_server.getConsoleSender()));
    }

    private enum Node implements PermissionNode
    {
        SEE,
        CHANGE;

        @Override
        public String path()
        {
            return "fireland.test." + name().toLowerCase(Locale.ROOT);
        }

        @Override
        public PermissionDefault defaultValue()
        {
            return PermissionDefault.FALSE;
        }

        @Override
        public String description()
        {
            return name();
        }
    }
}
