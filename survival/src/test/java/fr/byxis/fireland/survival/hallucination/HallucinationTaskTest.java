package fr.byxis.fireland.survival.hallucination;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.survival.SurvivalServer;
import fr.byxis.fireland.survival.infection.InfectionKind;
import java.time.Duration;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class HallucinationTaskTest
{
    private static final double PHANTOM_DICE = 0;
    private static final double FOOTSTEPS_DICE = 0.36;
    private static final int GROUND = 10;

    private final FakeIllusions m_illusions = new FakeIllusions();
    private SurvivalServer m_server;
    private World m_world;
    private PlayerMock m_anna;
    private double m_kindDice;
    private Footsteps m_footsteps;
    private Phantoms m_phantoms;
    private HallucinationTask m_task;

    @BeforeEach
    void setUp()
    {
        m_server = new SurvivalServer();
        m_world = m_server.get().addSimpleWorld("plain");
        layGround();
        m_anna = m_server.join("Anna");
        m_anna.teleport(new Location(m_world, 0.5, GROUND + 1, 0.5));
        HallucinationSettings settings = HallucinationSettings.from(
                SurvivalServer.shippedFile("infections.yml").getConfigurationSection("hallucinations"));
        m_footsteps = new Footsteps(m_illusions, m_server.infections()::isSuffering);
        m_phantoms = new Phantoms(m_illusions, new PhantomPlaces(m_illusions, () -> 0.5), settings.phantomTime(),
                m_server.infections()::isSuffering, m_server::now);
        m_task = new HallucinationTask(m_server.infections(), m_server.rules(),
                new HallucinationRules(settings, new TwoDice()::next), m_footsteps, m_phantoms, m_server::now);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void layGround()
    {
        for (int x = -20; x <= 20; x++)
        {
            for (int z = -20; z <= 20; z++)
            {
                m_world.getBlockAt(x, GROUND, z).setType(Material.STONE);
            }
        }
        for (int x = -2; x <= 1; x++)
        {
            for (int z = -2; z <= 1; z++)
            {
                m_world.loadChunk(x, z);
            }
        }
    }

    private void imagine(double _kindDice)
    {
        m_kindDice = _kindDice;
        m_server.infections().infect(m_anna, InfectionKind.PRIMARY);
        m_server.waitFor(Duration.ofMinutes(4));
        m_task.run(List.of(m_anna));
    }

    private void walk(int _steps)
    {
        for (int i = 0; i < _steps; i++)
        {
            m_footsteps.run(List.of(m_anna));
        }
    }

    private void turn(float _yaw)
    {
        Location place = m_anna.getLocation();
        place.setYaw(_yaw);
        m_anna.teleport(place);
    }

    private double distanceOf(Location _place)
    {
        return _place.distance(m_anna.getLocation());
    }

    @Test
    void theStepsComeCloserFromBehindAndStopBeforeThePlayer()
    {
        imagine(FOOTSTEPS_DICE);
        walk(12);

        List<Location> steps = m_illusions.steps();
        assertEquals(6, steps.size());
        assertTrue(steps.stream().allMatch(step -> step.getZ() < m_anna.getLocation().getZ()));
        assertTrue(distanceOf(steps.getFirst()) > distanceOf(steps.getLast()));
        assertFalse(m_footsteps.isHeardBy(m_anna));
    }

    @Test
    void theStepsStopWhenThePlayerTurnsAround()
    {
        imagine(FOOTSTEPS_DICE);
        walk(2);
        turn(180);
        walk(3);

        assertEquals(2, m_illusions.steps().size());
    }

    @Test
    void theStepsStopWithTheInfection()
    {
        imagine(FOOTSTEPS_DICE);
        walk(2);
        m_server.infections().cure(m_anna);
        walk(3);

        assertEquals(2, m_illusions.steps().size());
    }

    @Test
    void theCreatureStandsOnTheGroundInFrontOfThePlayer()
    {
        imagine(PHANTOM_DICE);

        Location place = m_illusions.visible().getFirst();
        assertEquals(GROUND + 1, place.getY());
        assertTrue(place.getZ() > m_anna.getLocation().getZ());
        assertTrue(distanceOf(place) > 9);
        assertTrue(m_anna.getLocation().subtract(place).toVector().angle(place.getDirection()) < 0.01);
    }

    @Test
    void theCreatureVanishesAfterFourSeconds()
    {
        imagine(PHANTOM_DICE);
        m_server.waitFor(Duration.ofMillis(3900));
        m_phantoms.run(List.of(m_anna));
        assertEquals(1, m_illusions.visible().size());
        assertEquals(1, m_illusions.turns().size());

        m_server.waitFor(Duration.ofMillis(100));
        m_phantoms.run(List.of(m_anna));

        assertEquals(List.of(), m_illusions.visible());
        assertFalse(m_phantoms.isSeenBy(m_anna));
    }

    @Test
    void theCreatureVanishesBeforeThePlayerCanTouchIt()
    {
        imagine(PHANTOM_DICE);
        m_anna.teleport(m_illusions.visible().getFirst().clone().subtract(0, 0, 6));

        m_phantoms.run(List.of(m_anna));

        assertEquals(List.of(), m_illusions.visible());
    }

    @Test
    void theCreatureVanishesWithTheInfectionAndInAnotherWorld()
    {
        imagine(PHANTOM_DICE);
        m_server.infections().cure(m_anna);
        m_phantoms.run(List.of(m_anna));
        assertEquals(List.of(), m_illusions.visible());

        imagine(PHANTOM_DICE);
        m_anna.teleport(new Location(m_server.get().addSimpleWorld("other"), 0, GROUND, 0));
        m_phantoms.run(List.of(m_anna));

        assertEquals(List.of(), m_illusions.visible());
    }

    @Test
    void aPlayerWhoLeavesIsForgotten()
    {
        imagine(PHANTOM_DICE);

        m_phantoms.run(List.of());

        assertFalse(m_phantoms.isSeenBy(m_anna));
    }

    @Test
    void whoSeesNoFreePlaceHearsStepsInstead()
    {
        m_illusions.buildWalls();

        imagine(PHANTOM_DICE);

        assertEquals(List.of(), m_illusions.visible());
        assertTrue(m_footsteps.isHeardBy(m_anna));
    }

    @Test
    void aPlayerImaginesOneThingAtATime()
    {
        imagine(PHANTOM_DICE);

        m_task.run(List.of(m_anna));

        assertEquals(1, m_illusions.visible().size());
    }

    @Test
    void theHealthyPlayersAndTheStaffImagineNothing()
    {
        m_task.run(List.of(m_anna));
        m_anna.setGameMode(GameMode.CREATIVE);
        imagine(PHANTOM_DICE);

        assertEquals(List.of(), m_illusions.visible());
        assertFalse(m_footsteps.isHeardBy(m_anna));
    }

    /** Always imagines something, then chooses what with the second dice. */
    private final class TwoDice
    {
        private boolean m_isSecond;

        double next()
        {
            double value = m_isSecond ? m_kindDice : 0;
            m_isSecond = !m_isSecond;
            return value;
        }
    }
}
