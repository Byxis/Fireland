package fr.byxis.fireland.survival.stealth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.core.message.TestMessages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Proxy;
import org.bukkit.World;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class SeasonCommandTest
{
    private final CommandDispatcher<CommandSourceStack> m_commands = new CommandDispatcher<>();
    private World m_world;
    private PlayerMock m_admin;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        m_world = server.addSimpleWorld("world");
        m_admin = server.addPlayer();
        m_admin.setOp(true);
        m_commands.getRoot().addChild(new SeasonCommand(TestMessages.create(), new SeasonCalendar(m_world)).build());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void run(String _command) throws CommandSyntaxException
    {
        m_commands.execute(_command, (CommandSourceStack) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {CommandSourceStack.class}, (proxy, method, arguments) -> m_admin));
    }

    private Season current()
    {
        return new SeasonCalendar(m_world).current();
    }

    @Test
    void isSummerUntilTheStaffChooses()
    {
        assertEquals(Season.SUMMER, current());
    }

    @Test
    void changesTheSeasonOfTheWorld() throws CommandSyntaxException
    {
        run("season winter");

        assertEquals(Season.WINTER, current());
    }

    @Test
    void showsTheSeasonWithoutChangingIt() throws CommandSyntaxException
    {
        run("season");

        assertEquals(Season.SUMMER, current());
        assertFalse(m_admin.nextMessage().isEmpty());
    }

    @Test
    void refusesAnUnknownSeason()
    {
        assertThrows(CommandSyntaxException.class, () -> run("season monsoon"));
    }

    @Test
    void refusesAPlayerWithoutThePermission()
    {
        m_admin.setOp(false);
        MockBukkit.getMock().getPluginManager().addPermission(new Permission("fireland.season.set",
                PermissionDefault.OP));

        assertThrows(CommandSyntaxException.class, () -> run("season winter"));
    }
}
