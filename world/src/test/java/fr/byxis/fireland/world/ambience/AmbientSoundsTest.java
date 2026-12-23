package fr.byxis.fireland.world.ambience;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.core.session.SessionListener;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.world.WorldSchema;
import java.sql.SQLException;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class AmbientSoundsTest
{
    private static final AmbientSoundSettings SETTINGS = new AmbientSoundSettings("ambient.cave", 100, 10, 30);

    private ServerMock m_server;
    private Database m_database;
    private Sessions m_sessions;
    private SessionStore<Boolean> m_choices;
    private PlayerMock m_player;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = MockBukkit.mock();
        m_database = TestDatabase.create();
        Logger logger = Logger.getLogger("test");
        WorldSchema.migrate(new MigrationRunner(m_database, logger));
        m_sessions = new Sessions(event ->
        {
        }, logger);
        m_choices = m_sessions.add(new AmbientSoundRepository(m_database));
        m_server.getPluginManager().registerEvents(new SessionListener(m_sessions, TestMessages.create(), logger),
                MockBukkit.createMockPlugin());
        m_player = m_server.addPlayer();
    }

    @AfterEach
    void tearDown()
    {
        m_sessions.close();
        m_database.close();
        MockBukkit.unmock();
    }

    private int heard(Sky _sky, double _roll)
    {
        m_player.clearSounds();
        new AmbientSounds(SETTINGS, m_choices, () -> _roll).run(_sky, m_server.getOnlinePlayers());
        return m_player.getHeardSounds().size();
    }

    private void toggle()
    {
        new AmbientSoundCommand(new CommandSupport(TestMessages.create(), null), m_choices).toggle(m_player);
    }

    @ParameterizedTest
    @CsvSource({"DAY, 0, 1", "DAY, 0.099, 1", "DAY, 0.1, 0", "NIGHT, 0.1, 1", "NIGHT, 0.299, 1", "NIGHT, 0.3, 0",
        "BLOOD_MOON, 0.299, 1", "BLOOD_MOON, 0.3, 0"})
    void theChancesDependOnTheSky(Sky _sky, double _roll, int _expected)
    {
        assertEquals(_expected, heard(_sky, _roll));
    }

    @Test
    void aPlayerCanTurnThemOffAndOn()
    {
        toggle();
        assertEquals(0, heard(Sky.NIGHT, 0));

        toggle();
        assertEquals(1, heard(Sky.NIGHT, 0));
    }
}
