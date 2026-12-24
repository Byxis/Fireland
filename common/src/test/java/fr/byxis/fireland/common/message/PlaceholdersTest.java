package fr.byxis.fireland.common.message;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PlaceholdersTest
{
    private static String write(TagResolver _placeholder)
    {
        return PlainTextComponentSerializer.plainText()
                .serialize(MiniMessage.miniMessage().deserialize("<value>", _placeholder));
    }

    @Test
    void writesAWholeNumber()
    {
        assertEquals("-1500", write(Placeholders.number("value", -1500)));
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "0.00, 0", "100, 100", "1500000, 1500000", "12.50, 12.5", "12.345, 12.35", "0.004, 0", "-3.10, -3.1"})
    void writesMoneyWithItsCentsOnlyIfThereAreSome(BigDecimal _amount, String _expected)
    {
        assertEquals(_expected, write(Placeholders.money("value", _amount)));
    }
}
