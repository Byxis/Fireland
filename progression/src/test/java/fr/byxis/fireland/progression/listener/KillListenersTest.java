package fr.byxis.fireland.progression.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.progression.ProgressionServer;
import fr.byxis.fireland.progression.level.ExperienceFile;
import fr.byxis.fireland.progression.nation.Nation;
import java.nio.file.Path;
import java.sql.SQLException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class KillListenersTest
{
    @TempDir
    private Path m_folder;

    private ProgressionServer m_server;
    private PlayerMock m_player;
    private PlayerMock m_victim;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new ProgressionServer(m_folder);
        m_player = m_server.economy().join("Anna");
        m_victim = m_server.economy().join("Ben");
        m_server.economy().get().getPluginManager().registerEvents(new PlayerKillListener(m_server.players(),
                m_server.levels(), m_server.nations(), m_server.clock()), m_server.economy().plugin());
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void kill()
    {
        m_victim.setKiller(m_player);
        m_victim.setHealth(0);
        m_victim.respawn();
    }

    @Test
    void theSameVictimCountsOnceADay()
    {
        m_server.nations().choose(m_player, Nation.OUTCASTS);
        kill();
        kill();
        assertEquals(1, m_server.nations().allegianceOf(m_player).kills());

        m_server.moveTo("2026-12-15T10:00:00Z");
        kill();
        assertEquals(2, m_server.nations().allegianceOf(m_player).kills());
    }

    @Test
    void aCreatureGivesExperienceAndAKill()
    {
        CreatureKills kills = new CreatureKills(
                ExperienceFile.load(m_folder, getClass().getClassLoader()), m_server.levels(), m_server.nations(),
                m_server.quests(), EconomyServer.logger());
        m_server.nations().choose(m_player, Nation.STATE);

        kills.count(m_player, "Exploseur");
        kills.count(m_player, "Unknown");

        assertEquals(15, m_server.levels().progressOf(m_player).experience());
        assertEquals(1, m_server.nations().allegianceOf(m_player).kills());
    }
}
