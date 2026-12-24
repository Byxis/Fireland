package fr.byxis.fireland.core.message;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.pointer.Pointers;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MessagesTest
{
    private static final MessageKey GREETING = () -> "greeting";
    private static final MessageKey ONLY_FRENCH = () -> "only-french";
    private static final MessageKey UNKNOWN = () -> "unknown.key";

    private Messages m_messages;

    @BeforeEach
    void setUp()
    {
        YamlConfiguration french = new YamlConfiguration();
        french.set("prefix", "<gold>F</gold> ");
        french.set("greeting", "Bonjour <name>");
        french.set("only-french", "Seulement en français");
        YamlConfiguration english = new YamlConfiguration();
        english.set("prefix", "<gold>F</gold> ");
        english.set("greeting", "Hello <name>");
        m_messages = new Messages(new Translations(Map.of(Language.FRENCH, french, Language.ENGLISH, english)),
                new Languages());
    }

    private static final class Reader implements Audience
    {
        private final Pointers m_pointers;
        private final List<String> m_received = new ArrayList<>();

        Reader(Locale _locale)
        {
            this.m_pointers = Pointers.builder().withStatic(Identity.LOCALE, _locale).build();
        }

        @Override
        public @NotNull Pointers pointers()
        {
            return m_pointers;
        }

        @Override
        public void sendMessage(@NotNull Component _message)
        {
            m_received.add(LegacyComponentSerializer.legacySection().serialize(_message));
        }
    }

    @Test
    void sendsToEachReaderInTheirLanguage()
    {
        Reader french = new Reader(Locale.FRANCE);
        Reader english = new Reader(Locale.UK);

        m_messages.success(Audience.audience(french, english), GREETING, Placeholder.unparsed("name", "Survivor"));

        assertEquals(List.of("§6F§r §aBonjour Survivor"), french.m_received);
        assertEquals(List.of("§6F§r §aHello Survivor"), english.m_received);
    }

    @Test
    void doesNotReadTagsInThePlaceholders()
    {
        Reader reader = new Reader(Locale.UK);

        m_messages.error(reader, GREETING, Placeholder.unparsed("name", "<gold>Survivor"));

        assertEquals(List.of("§6F§r §cHello <gold>Survivor"), reader.m_received);
    }

    @Test
    void fallsBackToFrenchThenToTheKey()
    {
        Reader reader = new Reader(Locale.UK);

        m_messages.info(reader, ONLY_FRENCH);
        m_messages.info(reader, UNKNOWN);

        assertEquals(List.of("§6F§r §7Seulement en français", "§6F§r §7unknown.key"), reader.m_received);
    }
}
