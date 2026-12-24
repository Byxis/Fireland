package fr.byxis.fireland.common.protection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.TestMessages;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.GameMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ProtectionsTest
{
    private static final Duration LENGTH = Duration.ofSeconds(30);

    private Instant m_now = Instant.EPOCH;
    private ServerMock m_server;
    private Protections m_protections;
    private PlayerMock m_player;
    private final List<String> m_shown = new ArrayList<>();

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_protections = new Protections(TestMessages.create(), () -> m_now);
        m_server.getPluginManager().registerEvents(m_protections, MockBukkit.createMockPlugin());
        m_player = new TitleReader();
        m_player.setInvulnerable(true);
        m_server.addPlayer(m_player);
        m_player.setGameMode(GameMode.SURVIVAL);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void waitFor(int _seconds)
    {
        for (int second = 0; second < _seconds; second++)
        {
            m_now = m_now.plusSeconds(1);
            m_protections.run(m_server.getOnlinePlayers());
        }
        for (Component text = m_player.nextComponentMessage(); text != null; text = m_player.nextComponentMessage())
        {
            m_shown.add(textOf(text));
        }
    }

    private static String textOf(Component _text)
    {
        return PlainTextComponentSerializer.plainText().serialize(_text).replace("prefix", "");
    }

    private void assertProtected(boolean _expected)
    {
        assertEquals(_expected, m_protections.isProtected(m_player));
        assertEquals(_expected, m_player.isInvulnerable());
    }

    @Test
    void aPlayerWhoJoinsIsNotProtected()
    {
        assertProtected(false);
        waitFor(1);
        assertTrue(m_shown.isEmpty());
    }

    @Test
    void protectsUntilTheEnd()
    {
        m_protections.start(m_player, LENGTH);

        waitFor(29);
        assertProtected(true);
        waitFor(1);
        assertProtected(false);
    }

    @Test
    void tellsTheStartTheMiddleAndTheEndOnce()
    {
        m_protections.start(m_player, LENGTH);
        assertEquals(List.of("protection.started"), m_shown);

        waitFor(14);
        assertEquals(1, m_shown.size());
        waitFor(1);
        assertEquals(List.of("protection.started", "protection.reminder"), m_shown);
        waitFor(14);
        assertEquals(2, m_shown.size());
        waitFor(5);
        assertEquals(List.of("protection.started", "protection.reminder", "protection.ended"), m_shown);
    }

    @Test
    void aShortProtectionHasNoReminder()
    {
        m_protections.start(m_player, Duration.ofSeconds(5));

        waitFor(5);

        assertEquals(List.of("protection.started", "protection.ended"), m_shown);
    }

    @Test
    void theLatestEndWins()
    {
        m_protections.start(m_player, LENGTH);
        m_protections.start(m_player, Duration.ofSeconds(5));
        waitFor(6);
        assertProtected(true);

        m_protections.start(m_player, LENGTH);
        waitFor(29);
        assertProtected(true);
        waitFor(1);
        assertProtected(false);
    }

    @Test
    void endsWithoutAMessage()
    {
        m_protections.start(m_player, LENGTH);
        m_shown.clear();

        m_protections.end(m_player);

        assertProtected(false);
        waitFor(30);
        assertTrue(m_shown.isEmpty());
    }

    @Test
    void leavesAloneAnInvulnerablePlayerWithoutAProtection()
    {
        m_player.setInvulnerable(true);

        m_protections.end(m_player);

        assertTrue(m_player.isInvulnerable());
    }

    @Test
    void endsWithTheDeath()
    {
        m_protections.start(m_player, LENGTH);

        m_player.setHealth(0);

        assertProtected(false);
    }

    @Test
    void endsWithTheDisconnection()
    {
        m_protections.start(m_player, LENGTH);

        m_player.disconnect();

        assertProtected(false);
    }

    @ParameterizedTest
    @EnumSource(value = GameMode.class, names = {"CREATIVE", "SPECTATOR"})
    void endsInAModeThatDoesNotNeedIt(GameMode _mode)
    {
        m_protections.start(m_player, LENGTH);

        m_player.setGameMode(_mode);

        assertFalse(m_protections.isProtected(m_player));
    }

    @Test
    void goesOnInAdventureMode()
    {
        m_protections.start(m_player, LENGTH);

        m_player.setGameMode(GameMode.ADVENTURE);

        assertProtected(true);
    }

    private final class TitleReader extends PlayerMock
    {
        private TitleReader()
        {
            super(m_server, "Anna");
        }

        @Override
        public void showTitle(Title _title)
        {
            m_shown.add(textOf(_title.subtitle()));
        }
    }
}
