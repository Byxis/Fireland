package fr.byxis.fireland.progression.grade;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.message.TestMessages;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class GradeListenerTest
{
    @TempDir
    private Path m_folder;

    private final Set<Player> m_infected = new HashSet<>();
    private PlayerMock m_player;
    private GradeListener m_listener;

    @BeforeEach
    void setUp()
    {
        m_player = MockBukkit.mock().addPlayer("Anna");
        m_player.addAttachment(MockBukkit.createMockPlugin(), "fireland.message.admin", true);
        m_listener = new GradeListener(GradeMessages.load(m_folder, getClass().getClassLoader()),
                TestMessages.create(), m_infected::contains);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void onlyThoseWhoSeeAPlayerKnowThatTheyLeave()
    {
        PlayerMock staff = MockBukkit.getMock().addPlayer("Boris");
        PlayerMock reader = MockBukkit.getMock().addPlayer("Carl");
        reader.hidePlayer(MockBukkit.createMockPlugin(), m_player);
        read(staff);
        read(reader);

        m_listener.onQuit(new PlayerQuitEvent(m_player, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));

        assertEquals(2, read(staff));
        assertEquals(0, read(reader));
    }

    private static int read(PlayerMock _player)
    {
        int count = 0;
        while (_player.nextComponentMessage() != null)
        {
            count++;
        }
        return count;
    }

    @Test
    void theInfectionIsKnownEvenIfTheDeathCuresIt()
    {
        PlayerDeathEvent event = new PlayerDeathEvent(m_player,
                DamageSource.builder(DamageType.GENERIC).build(), new ArrayList<>(), 0, "");
        m_infected.add(m_player);
        m_listener.onDying(event);
        m_infected.clear();
        m_listener.onDeath(event);

        assertEquals("Anna a succombé au virus",
                PlainTextComponentSerializer.plainText().serialize(event.deathMessage()));
    }
}
