package fr.byxis.fireland.nest.expedition;

import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.Languages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.nest.NestMessage;
import fr.byxis.fireland.nest.TestNests;
import java.util.Optional;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.pointer.Pointers;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class GroupMessagesTest
{
    private ServerMock m_server;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void writesTheNameOfTheNestInTheChosenLanguage()
    {
        YamlConfiguration texts = new YamlConfiguration();
        texts.set(NestMessage.GROUP_WELCOME.path(), "<nest>");
        Languages languages = new Languages();
        GroupMessages messages = new GroupMessages(TestMessages.create(languages, texts));
        PlayerMock player = new IdentifiedPlayer(m_server);

        for (Language language : Language.values())
        {
            languages.follow(reader -> Optional.of(language));
            messages.welcome(player, TestNests.nest("crypte"));

            assertTrue(player.nextMessage().endsWith("crypte " + language));
        }
    }

    private static class IdentifiedPlayer extends PlayerMock
    {
        IdentifiedPlayer(ServerMock _server)
        {
            super(_server, "Anna");
        }

        @Override
        public Pointers pointers()
        {
            return Pointers.builder().withStatic(Identity.UUID, getUniqueId()).build();
        }
    }
}
