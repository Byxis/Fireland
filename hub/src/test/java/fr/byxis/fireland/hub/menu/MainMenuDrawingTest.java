package fr.byxis.fireland.hub.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.message.Language;
import java.math.BigDecimal;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class MainMenuDrawingTest
{
    private static final String DRAWINGS_AND_SPACES = "[\\uE000-\\uF8FF]+";

    private static String numbers(String _money, Optional<Integer> _tokens)
    {
        Component title = MainMenuDrawing.of(Language.FRENCH, new MenuFigures(new BigDecimal(_money), _tokens, 12));
        return PlainTextComponentSerializer.plainText().serialize(title).replaceAll(DRAWINGS_AND_SPACES, " ").strip();
    }

    @Test
    void writesTheNumbersOfThePlayer()
    {
        assertEquals("12 2450$ 35\u26C1", numbers("2450.99", Optional.of(35)));
    }

    @Test
    void tokensThatAreNotKnownYetAreAQuestionMark()
    {
        assertEquals("12 0$ ?\u26C1", numbers("0", Optional.empty()));
    }
}
