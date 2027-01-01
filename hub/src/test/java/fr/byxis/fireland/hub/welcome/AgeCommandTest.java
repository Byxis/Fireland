package fr.byxis.fireland.hub.welcome;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.core.persistence.CoreSchema;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.player.PlayerRepository;
import fr.byxis.fireland.hub.player.AgeAnswer;
import fr.byxis.fireland.hub.player.HubPlayer;
import fr.byxis.fireland.hub.player.HubPlayers;
import fr.byxis.fireland.hub.player.MemoryHubPlayers;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class AgeCommandTest
{
    private static final UUID ANNA = UUID.randomUUID();
    private static final HubPlayer TOO_YOUNG = HubPlayer.NEW.withAge(new AgeAnswer(false, Instant.EPOCH));

    private ServerMock m_server;
    private Database m_database;
    private MemoryHubPlayers m_memory;
    private CommandRunner m_commands;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = MockBukkit.mock();
        m_database = TestDatabase.create();
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        CoreSchema.migrate(new MigrationRunner(m_database, logger));
        PlayerDirectory directory = new PlayerDirectory(new PlayerRepository(m_database));
        directory.register(ANNA, "Anna");
        m_memory = new MemoryHubPlayers();
        m_commands = new CommandRunner(new AgeCommand(new CommandSupport(TestMessages.create(), directory),
                new HubPlayers(m_memory, m_memory.store()), Runnable::run, logger));
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
        MockBukkit.unmock();
    }

    private void assertSays(String _message, String _command) throws CommandSyntaxException
    {
        assertEquals(List.of(_message), m_commands.run(m_server.getConsoleSender(), _command));
    }

    @Test
    void unblocksAPlayerWhoWasJustRefused() throws CommandSyntaxException
    {
        m_memory.save(ANNA, TOO_YOUNG);
        m_memory.connect(ANNA, "Anna");

        assertSays("age.unblocked", "age unblock Anna");

        assertNull(m_memory.load(ANNA).age());
        assertNull(m_memory.store().find(ANNA).orElseThrow().age());
    }

    @Test
    void saysWhenThePlayerIsNotBlockedOrUnknown() throws CommandSyntaxException
    {
        assertSays("age.not-blocked", "age unblock Anna");
        assertSays("command.unknown-player", "age unblock Nobody");
    }

    @Test
    void saysWhenTheDatabaseFails() throws CommandSyntaxException
    {
        m_memory.save(ANNA, TOO_YOUNG);
        m_memory.breakDown();

        assertSays("age.unavailable", "age unblock Anna");

        assertTrue(m_memory.load(ANNA).isBlocked());
    }
}
