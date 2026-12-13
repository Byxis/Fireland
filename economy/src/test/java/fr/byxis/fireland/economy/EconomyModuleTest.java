package fr.byxis.fireland.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.permission.PermissionRegistrar;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.economy.token.TokenRepository;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.milkbowl.vault.economy.Economy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EconomyModuleTest
{
    private static final int MAXIMUM_TICKS = 500;

    @TempDir
    private Path m_folder;

    private EconomyServer m_server;
    private EconomyModule m_module;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        Economy economy = (Economy) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {Economy.class},
                (proxy, method, arguments) -> 0.0);
        m_module = new EconomyModule(m_server.plugin(), m_server.database().get(), m_server.messages(),
                m_server.players(), new Sessions(EconomyServer.logger()), economy);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void waitForBalance(UUID _player, int _balance) throws InterruptedException
    {
        Optional<Integer> expected = Optional.of(_balance);
        for (int i = 0; i < MAXIMUM_TICKS && !m_module.tokens().balance(_player).equals(expected); i++)
        {
            m_server.get().getScheduler().performOneTick();
            Thread.sleep(10);
        }
        assertEquals(expected, m_module.tokens().balance(_player));
    }

    @Test
    void copiesTheOldTokensThenKeepsWhatWasGivenJustBeforeTheStop() throws IOException, InterruptedException
    {
        UUID player = UUID.randomUUID();
        Path file = Files.writeString(m_folder.resolve("jetonsdb.yml"), player + ": 12\n");
        m_module.start(file);
        m_module.tokens().connect(player);
        waitForBalance(player, 12);

        m_module.tokens().give(player, 3, Reason.QUEST, "");
        m_module.stop();
        assertEquals(15, new TokenRepository(m_server.database().get(), Clock.systemUTC()).findBalance(player));
    }

    @Test
    void declaresItsCommandsAndPermissions()
    {
        assertEquals(List.of("tokens", "invoices", "bank", "booster"),
                m_module.commands().stream().map(command -> command.build().getName()).toList());
        assertTrue(m_module.commands().stream().noneMatch(command -> command.description().isBlank()));
        new PermissionRegistrar(m_server.get().getPluginManager()).register(List.of(EconomyPermission.values()));
    }
}
