package fr.byxis.fireland.hub.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MentionsTest
{
    private static final Mentions MENTIONS = new Mentions(List.of("Bob", "Anna_1"), false);
    private static final Mentions WITH_EVERYONE = new Mentions(List.of("Bob"), true);

    private static String highlight(Mentions _mentions, Component _message)
    {
        return LegacyComponentSerializer.legacySection().serialize(_mentions.highlight(_message));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Bob", "@Bob", "hello Bob", "@BOB, come", "(@Bob)", "d'Bob", "Bob!"})
    void findsAWholeNameWithOrWithoutTheSign(String _text)
    {
        assertEquals(Set.of("Bob"), MENTIONS.findNames(_text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Bobby", "@Bobby", "Bob_", "Bob2", "aBob", "éBob", "mail@Bob", "@@Bob", "nobody", "bob"})
    void ignoresANameInsideAnotherWord(String _text)
    {
        assertTrue(MENTIONS.findNames(_text).isEmpty());
    }

    @Test
    void findsEachNameOnce()
    {
        assertEquals(Set.of("Bob", "Anna_1"), MENTIONS.findNames("@bob Anna_1 Bob"));
    }

    @Test
    void showsTheNameWithTheSignAndItsCapitals()
    {
        assertEquals("hi §6@§e§lBob§r!", highlight(MENTIONS, Component.text("hi @bob!")));
        assertEquals("§6@§e§lBob", highlight(MENTIONS, Component.text("Bob")));
    }

    @Test
    void keepsTheColorOfTheRestOfTheLine()
    {
        assertEquals("§chi §6@§e§lBob§c!", highlight(MENTIONS, Component.text("hi Bob!", NamedTextColor.RED)));
    }

    @Test
    void doesNotChangeAMessageWithoutMention()
    {
        Component message = Component.text("hi everyone, @everyone and Bobby");

        assertEquals(message, MENTIONS.highlight(message));
    }

    @Test
    void mentionsEveryoneOnlyWithTheSignAndTheRight()
    {
        assertTrue(WITH_EVERYONE.isForEveryone("hi @Everyone!"));
        assertFalse(WITH_EVERYONE.isForEveryone("hi everyone"));
        assertFalse(WITH_EVERYONE.isForEveryone("@everyones"));
        assertFalse(MENTIONS.isForEveryone("@everyone"));
        assertEquals("§6@§e§leveryone", highlight(WITH_EVERYONE, Component.text("@Everyone")));
    }

    @Test
    void findsNothingWhenNobodyCanBeMentioned()
    {
        Mentions nobody = new Mentions(List.of(), false);
        Component message = Component.text("@ hello");

        assertEquals(message, nobody.highlight(message));
        assertTrue(nobody.findNames("@ hello").isEmpty());
    }
}
