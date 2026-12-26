package fr.byxis.fireland.survival.vitals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.survival.SurvivalServer;
import fr.byxis.fireland.survival.infection.InfectionKind;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class LowHealthTaskTest
{
    private static final double PRECISION = 0.001;

    private final Map<Player, Double> m_screens = new HashMap<>();
    private SurvivalServer m_server;
    private PlayerMock m_anna;
    private LowHealthTask m_task;

    @BeforeEach
    void setUp()
    {
        m_server = new SurvivalServer();
        m_anna = m_server.join("Anna");
        m_task = new LowHealthTask(m_server.infections(), m_screens::put);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void run()
    {
        m_task.run(List.of(m_anna));
    }

    @Test
    void leavesAHealthyPlayerAlone()
    {
        m_anna.setHealth(7);

        run();

        assertEquals(0, m_screens.get(m_anna));
        assertTrue(m_anna.getHeardSounds().isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"6.5, 0, 0.071", "6, 0.3, 0.143", "3.5, 0.8, 0.5", "0.5, 0.892, 0.929"})
    void beatsAndReddensMoreWithLessHealth(double _health, double _redness, float _volume)
    {
        m_anna.setHealth(_health);

        run();

        assertEquals(_redness, m_screens.get(m_anna), PRECISION);
        assertEquals(1, m_anna.getHeardSounds().size());
        assertEquals(_volume, m_anna.getHeardSounds().getFirst().getVolume(), PRECISION);
    }

    @Test
    void leavesTheScreenOfAnInfectedPlayerToTheInfection()
    {
        m_server.infections().infect(m_anna, InfectionKind.PRIMARY);
        m_anna.clearSounds();
        m_anna.setHealth(3);

        run();

        assertTrue(m_screens.isEmpty());
        assertEquals(1, m_anna.getHeardSounds().size());
    }

    @Test
    void clearsTheScreenOfTheStaffInCreativeMode()
    {
        m_server.infections().infect(m_anna, InfectionKind.PRIMARY);
        m_anna.clearSounds();
        m_anna.setHealth(3);
        m_anna.setGameMode(GameMode.CREATIVE);

        run();

        assertEquals(0, m_screens.get(m_anna));
        assertTrue(m_anna.getHeardSounds().isEmpty());
    }
}
