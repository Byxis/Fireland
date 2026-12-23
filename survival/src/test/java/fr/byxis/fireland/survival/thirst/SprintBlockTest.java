package fr.byxis.fireland.survival.thirst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.GameMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class SprintBlockTest
{
    private final Map<UUID, Boolean> m_thirsty = new HashMap<>();
    private final SprintBlock m_block = new SprintBlock(player -> m_thirsty.getOrDefault(player, false));
    private RecordingPlayer m_player;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        m_player = new RecordingPlayer(server);
        server.addPlayer(m_player);
        m_player.setGameMode(GameMode.SURVIVAL);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void run()
    {
        m_block.run(List.of(m_player));
    }

    @Test
    void showsAHungerTooHighToSprintToAThirstyPlayer()
    {
        m_thirsty.put(m_player.getUniqueId(), true);
        m_player.setSprinting(true);

        run();

        assertEquals(List.of("food 6"), m_player.m_updates);
        assertFalse(m_player.isSprinting());
    }

    @Test
    void neverShowsMoreFoodThanThePlayerHas()
    {
        m_thirsty.put(m_player.getUniqueId(), true);
        m_player.setFoodLevel(2);

        run();

        assertEquals(List.of("food 2"), m_player.m_updates);
    }

    @Test
    void givesTheRealHungerBackOnce()
    {
        m_thirsty.put(m_player.getUniqueId(), true);
        run();
        m_thirsty.put(m_player.getUniqueId(), false);

        run();
        run();

        assertEquals(List.of("food 6", "real"), m_player.m_updates);
    }

    @Test
    void leavesTheStaffInCreative()
    {
        m_thirsty.put(m_player.getUniqueId(), true);
        m_player.setGameMode(GameMode.CREATIVE);

        run();

        assertEquals(List.of(), m_player.m_updates);
    }

    private static final class RecordingPlayer extends PlayerMock
    {
        private final List<String> m_updates = new ArrayList<>();

        private RecordingPlayer(ServerMock _server)
        {
            super(_server, "Anna");
        }

        @Override
        public void sendHealthUpdate(double _health, int _food, float _saturation)
        {
            m_updates.add("food " + _food);
        }

        @Override
        public void sendHealthUpdate()
        {
            m_updates.add("real");
        }
    }
}
