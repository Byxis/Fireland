package fr.byxis.fireland.hub.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.hub.HubPermission;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.HashSet;
import java.util.Set;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class MentionListenerTest
{
    private ServerMock m_server;
    private PlayerMock m_author;
    private PlayerMock m_reader;
    private Set<Audience> m_viewers;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_server.getPluginManager().registerEvents(new MentionListener(m_server), MockBukkit.createMockPlugin());
        m_author = m_server.addPlayer("Anna");
        m_reader = m_server.addPlayer("Ben");
        m_viewers = new HashSet<>(Set.of(m_author, m_reader, m_server.getConsoleSender()));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private AsyncChatEvent create(String _text)
    {
        Component message = Component.text(_text);
        return new AsyncChatEvent(false, m_author, m_viewers, ChatRenderer.defaultRenderer(), message, message,
                SignedMessage.system(_text, message));
    }

    private String say(String _text)
    {
        AsyncChatEvent event = create(_text);
        m_server.getPluginManager().callEvent(event);
        return PlainTextComponentSerializer.plainText().serialize(event.message());
    }

    private void assertNotes(int _count, PlayerMock _player)
    {
        assertEquals(_count, _player.getHeardSounds().size());
    }

    @Test
    void warnsOnceAPlayerWhoIsNamedTwice()
    {
        assertEquals("@Ben, are you here @Ben?", say("Ben, are you here @ben?"));

        assertNotes(1, m_reader);
        assertNotes(0, m_author);
    }

    @Test
    void doesNotWarnTheAuthor()
    {
        assertEquals("I am @Anna", say("I am Anna"));

        assertNotes(0, m_author);
        assertNotes(0, m_reader);
    }

    @Test
    void doesNotWarnForACancelledMessage()
    {
        AsyncChatEvent event = create("@Ben");
        event.setCancelled(true);

        m_server.getPluginManager().callEvent(event);

        assertNotes(0, m_reader);
    }

    @Test
    void doesNotWarnAPlayerWhoDoesNotReceiveTheMessage()
    {
        m_viewers.remove(m_reader);

        assertEquals("@Ben", say("@Ben"));

        assertNotes(0, m_reader);
    }

    @Test
    void keepsTheSecretOfAHiddenPlayer()
    {
        m_author.hidePlayer(MockBukkit.createMockPlugin("Vanish"), m_reader);

        assertEquals("is Ben here?", say("is Ben here?"));

        assertNotes(0, m_reader);
    }

    @Test
    void warnsEveryoneOnlyWithThePermission()
    {
        say("@everyone");
        assertNotes(0, m_reader);

        m_author.addAttachment(MockBukkit.createMockPlugin("Permissions"), HubPermission.CHAT_EVERYONE.path(), true);
        say("@everyone and Ben");

        assertNotes(1, m_reader);
        assertNotes(0, m_author);
    }
}
