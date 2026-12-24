package fr.byxis.fireland.faction.bunker;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.faction.Refusal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BunkerSkinsTest
{
    @TempDir
    private Path m_folder;

    private BunkerServer m_server;
    private PlayerMock m_leader;
    private PlayerMock m_member;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new BunkerServer(m_folder);
        m_leader = m_server.join("Anna");
        m_member = m_server.join("Ben");
        m_server.settle(m_leader, "Loups", m_member);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    private Optional<MessageKey> choose(PlayerMock _player, String _skin)
    {
        BunkerSkin skin = m_server.rules().skins().stream().filter(known -> known.id().equals(_skin)).findFirst()
                .orElseThrow();
        return m_server.services().skins().choose(_player, skin);
    }

    private void own(String _skin)
    {
        m_leader.addAttachment(m_server.economy().plugin(), "fireland.bunker.skin." + _skin, true);
    }

    private static Optional<MessageKey> refused(MessageKey _reason)
    {
        return Optional.of(_reason);
    }

    @Test
    void theLookIsBuiltAfterTheWarning()
    {
        own("tropical");

        assertEquals(Optional.empty(), choose(m_leader, "tropical"));
        assertEquals(refused(BunkerRefusal.UNDER_WORKS), choose(m_leader, "default"));
        m_server.finishWorks();

        assertEquals("tropical1@1", m_server.built().getLast());
    }

    @Test
    void theReasonOfARefusalIsGiven()
    {
        assertEquals(refused(BunkerRefusal.NOT_INSIDE), choose(m_member, "tropical"));
        m_server.services().visits().enter(m_member);
        assertEquals(refused(Refusal.NOT_ALLOWED), choose(m_member, "tropical"));
        assertEquals(refused(BunkerRefusal.SKIN_UNCHANGED), choose(m_leader, "default"));
        assertEquals(refused(BunkerRefusal.SKIN_LOCKED), choose(m_leader, "tropical"));
        own("glace");
        m_server.hideSkin("glace");
        assertEquals(refused(BunkerRefusal.SKIN_MISSING), choose(m_leader, "glace"));
        assertEquals(Optional.empty(), m_server.services().skins().nextChangeOf(m_server.bunkerOf(m_leader)));
    }

    @Test
    void aLookIsKeptForSevenDays()
    {
        own("tropical");
        choose(m_leader, "tropical");
        m_server.finishWorks();
        m_server.services().visits().enter(m_leader);
        m_server.wait(Duration.ofDays(7).minusSeconds(1));
        assertEquals(refused(BunkerRefusal.SKIN_TOO_SOON), choose(m_leader, "default"));

        m_server.wait(Duration.ofSeconds(1));
        assertEquals(Optional.empty(), choose(m_leader, "default"));
    }
}
