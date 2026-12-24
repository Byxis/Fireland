package fr.byxis.fireland.survival.infection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.survival.SurvivalPermission;
import fr.byxis.fireland.survival.SurvivalServer;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class InfectionCommandTest
{
    private final CommandDispatcher<CommandSourceStack> m_commands = new CommandDispatcher<>();
    private SurvivalServer m_server;
    private PlayerMock m_staff;
    private PlayerMock m_anna;

    @BeforeEach
    void setUp()
    {
        m_server = new SurvivalServer();
        m_staff = m_server.join("Staff");
        m_anna = m_server.join("Anna");
        m_commands.getRoot().addChild(
                new InfectionCommand(new CommandSupport(m_server.messages(), null), m_server.infections()).build());
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void allow(SurvivalPermission _permission)
    {
        m_staff.addAttachment(MockBukkit.createMockPlugin(), _permission.path(), true);
    }

    private List<String> run(String _command) throws CommandSyntaxException
    {
        m_commands.execute(_command, (CommandSourceStack) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {CommandSourceStack.class}, (proxy, method, arguments) -> m_staff));
        return SurvivalServer.read(m_staff);
    }

    @Test
    void infectsWithTheChosenKind() throws CommandSyntaxException
    {
        allow(SurvivalPermission.INFECTION_GIVE);

        assertEquals(List.of("infection.given"), run("infection give Anna mycelial"));

        assertEquals(Optional.of(InfectionKind.MYCELIAL), m_server.infectionOf(m_anna));
        assertThrows(CommandSyntaxException.class, () -> run("infection give Anna flu"));
    }

    @Test
    void healsOnlyAnInfectedPlayer() throws CommandSyntaxException
    {
        allow(SurvivalPermission.INFECTION_CURE);
        m_server.infections().infect(m_anna, InfectionKind.PRIMARY);

        assertEquals(List.of("infection.removed"), run("infection cure Anna"));
        assertEquals(List.of("infection.not-infected"), run("infection cure Anna"));

        assertEquals(Optional.empty(), m_server.infectionOf(m_anna));
    }

    @Test
    void eachActionNeedsItsPermission()
    {
        allow(SurvivalPermission.INFECTION_CURE);

        assertThrows(CommandSyntaxException.class, () -> run("infection give Anna primary"));
    }
}
