package fr.byxis.fireland.survival.thirst;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.survival.SurvivalServer;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ThirstTaskTest
{
    private SurvivalServer m_server;

    @BeforeEach
    void setUp()
    {
        m_server = new SurvivalServer();
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    @Test
    void theBarShowsTheThirstAndNoVanillaLevel()
    {
        PlayerMock player = m_server.join("Anna");
        player.setLevel(7);
        ThirstRules rules = new ThirstRules(ThirstSettings.from(SurvivalServer.shippedFile("thirst.yml")), () -> 0);

        new ThirstTask(m_server.thirst(), rules, m_server.messages(), m_server::now).run(List.of(player));

        assertEquals(0, player.getLevel());
        assertEquals(1, player.getExp());
    }
}
