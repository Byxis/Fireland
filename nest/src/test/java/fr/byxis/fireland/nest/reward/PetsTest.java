package fr.byxis.fireland.nest.reward;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.nest.NestServer;
import java.sql.SQLException;
import java.time.Instant;
import net.kyori.adventure.text.Component;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class PetsTest
{
    private static final String PET = "fireland.pet.martyr";

    private NestServer m_server;
    private Pets m_pets;
    private PlayerMock m_anna;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new NestServer();
        m_pets = new Pets(m_server.economy().plugin(), m_server.completions());
        m_anna = m_server.join("Anna");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void connect()
    {
        m_pets.onJoin(new PlayerJoinEvent(m_anna, Component.empty()));
    }

    @Test
    void aPlayerFindsTheirPetAgain()
    {
        m_server.completions().update(m_anna.getUniqueId(),
                current -> current.withSuccess("crypte", true, PET, Instant.EPOCH));

        connect();

        assertTrue(m_anna.hasPermission(PET));
    }

    @Test
    void aSuccessWithoutPetGivesNothing()
    {
        m_server.completions().update(m_anna.getUniqueId(),
                current -> current.withSuccess("crypte", true, null, Instant.EPOCH));

        connect();

        assertFalse(m_anna.hasPermission(PET));
    }
}
