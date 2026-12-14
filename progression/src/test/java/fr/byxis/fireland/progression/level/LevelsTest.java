package fr.byxis.fireland.progression.level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.progression.ProgressionServer;
import java.nio.file.Path;
import java.sql.SQLException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class LevelsTest
{
    @TempDir
    private Path m_folder;

    private ProgressionServer m_server;
    private Levels m_levels;
    private PlayerMock m_player;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new ProgressionServer(m_folder);
        m_levels = m_server.levels();
        m_player = m_server.economy().join("Anna");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    @Test
    void severalLevelsAtOnceGiveOneEvent()
    {
        m_levels.addExperience(m_player, 20 + 40 + 5);

        assertEquals(new LevelProgress(2, 5), m_levels.progressOf(m_player));
        LevelReachedEvent event = m_server.events(LevelReachedEvent.class).getFirst();
        assertEquals(0, event.getPreviousLevel());
        assertEquals(2, event.getLevel());
        assertEquals(1, m_server.events(LevelReachedEvent.class).size());
    }

    @Test
    void theBoosterIncreasesWhatTheGameGivesButNotWhatTheStaffGives()
    {
        m_server.boost(50);

        m_levels.addExperience(m_player, 4);
        assertEquals(6, m_levels.progressOf(m_player).experience());
        m_levels.grant(m_player, 4);
        assertEquals(10, m_levels.progressOf(m_player).experience());
    }

    @Test
    void theStaffCanLowerALevelWithoutAnEvent()
    {
        m_levels.set(m_player, 30);
        m_levels.set(m_player, 10);

        assertEquals(10, m_levels.levelOf(m_player));
        assertEquals(1, m_server.events(LevelReachedEvent.class).size());
    }

    @Test
    void aShopOpensAtItsLevel()
    {
        m_levels.set(m_player, 24);
        assertFalse(m_levels.opens(m_player, "passb"));
        m_levels.set(m_player, 25);
        assertTrue(m_levels.opens(m_player, "passb"));
        assertTrue(m_levels.opens(m_player, "unknown"));
    }

    @Test
    void aPlayerWhoLeftReceivesNothing()
    {
        PlayerMock stranger = m_server.economy().get().addPlayer("Ben");

        m_levels.addExperience(stranger, 1000);

        assertEquals(0, m_levels.levelOf(stranger));
    }
}
