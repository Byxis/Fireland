package fr.byxis.fireland.hub.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fr.byxis.fireland.core.message.Language;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Follow the title as the game does, with the widths of the resource pack.
 */
class DrawnTitleTest
{
    private static final Path PACK = Path.of("..", "resource-pack", "assets", "fireland");
    private static final int TITLE_X = 8;

    /**
     * A text of the title and where the game writes it.
     */
    private record Written(String text, int position)
    {
    }

    private static JsonObject menuFont() throws IOException
    {
        return new Gson().fromJson(Files.readString(PACK.resolve("font/menu.json")), JsonObject.class);
    }

    private static Map<Integer, Integer> spaces() throws IOException
    {
        Map<Integer, Integer> advances = new HashMap<>();
        for (Map.Entry<String, JsonElement> space : menuFont().getAsJsonArray("providers").get(0).getAsJsonObject()
                .getAsJsonObject("advances").entrySet())
        {
            advances.put(space.getKey().codePointAt(0), space.getValue().getAsInt());
        }
        return advances;
    }

    private static int barWidth(String _text)
    {
        return _text.length() * 6;
    }

    private static List<Written> read(Component _title) throws IOException
    {
        Map<Integer, Integer> spaces = spaces();
        List<Written> written = new ArrayList<>();
        int position = TITLE_X;
        for (Component child : _title.children())
        {
            String text = ((TextComponent) child).content();
            boolean isSpace = DrawnTitle.FONT.equals(child.font()) && text.chars().allMatch(spaces::containsKey);
            if (isSpace)
            {
                position += text.chars().map(spaces::get).sum();
                continue;
            }
            written.add(new Written(text, position));
            if (DrawnTitle.FONT.equals(child.font()))
            {
                position += DrawnTitle.DRAWING_ADVANCE;
            }
            else
            {
                position += DrawnTitle.LEVEL_FONT.equals(child.font()) ? text.length() * 4 : barWidth(text);
            }
        }
        return written;
    }

    private static Component title(String _money, Optional<Integer> _tokens, int _level)
    {
        return DrawnTitle.of(Language.FRENCH, new MenuFigures(new BigDecimal(_money), _tokens, _level));
    }

    @Test
    void everyNumberIsAtItsPlace() throws IOException
    {
        assertEquals(List.of(new Written("\uE000", -28), new Written("12", 146), new Written("2450$", 11),
                new Written("35", 81), new Written("\u26C1", 93)), read(title("2450.99", Optional.of(35), 12)));
    }

    @ParameterizedTest
    @CsvSource({"0, 0, 1", "9999999, 999, 100", "123456789, 12345, 7"})
    void theTokensDoNotMoveWithTheOtherNumbers(String _money, int _tokens, int _level) throws IOException
    {
        assertEquals(81, read(title(_money, Optional.of(_tokens), _level)).get(3).position());
    }

    @Test
    void tokensThatAreNotKnownYetAreAQuestionMark() throws IOException
    {
        assertEquals("?", read(title("0", Optional.empty(), 1)).get(3).text());
    }

    @ParameterizedTest
    @EnumSource(Language.class)
    void theDrawingOfEachLanguageHasTheWidthOfTheCode(Language _language) throws IOException
    {
        BufferedImage image = ImageIO.read(PACK.resolve("textures/font/menu_" + _language.code() + ".png").toFile());
        int lastColumn = IntStream.range(0, image.getWidth())
                .filter(x -> IntStream.range(0, image.getHeight()).anyMatch(y -> image.getRGB(x, y) >>> 24 != 0))
                .max().orElseThrow();

        assertEquals(DrawnTitle.DRAWING_ADVANCE, lastColumn + 2);
        JsonObject drawing = menuFont().getAsJsonArray("providers").get(1 + _language.ordinal()).getAsJsonObject();
        assertEquals("fireland:font/menu_" + _language.code() + ".png", drawing.get("file").getAsString());
        assertEquals(image.getHeight(), drawing.get("height").getAsInt());
        Component title = DrawnTitle.of(_language, new MenuFigures(BigDecimal.ZERO, Optional.of(0), 1));
        assertEquals(drawing.getAsJsonArray("chars").get(0).getAsString(), read(title).getFirst().text());
    }
}
