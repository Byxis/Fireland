package fr.byxis.fireland;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import javax.imageio.ImageIO;

/**
 * Measures the letters of the notebook as the game does, from the files of the resource pack. This class contains no test.
 */
final class NotebookFont
{
    private static final String NAMESPACE = "fireland:";

    private final Map<Integer, Integer> m_widths;

    private NotebookFont(Map<Integer, Integer> _widths)
    {
        this.m_widths = Map.copyOf(_widths);
    }

    /**
     * Read a font.
     *
     * @param _file the file of the folder {@code font}
     * @return the font
     * @throws IOException if the font or one of its images cannot be read
     */
    static NotebookFont read(Path _file) throws IOException
    {
        Map<Integer, Integer> widths = new HashMap<>();
        Path textures = _file.getParent().resolveSibling("textures");
        for (JsonElement element : JsonParser.parseString(Files.readString(_file)).getAsJsonObject().getAsJsonArray("providers"))
        {
            JsonObject provider = element.getAsJsonObject();
            switch (provider.get("type").getAsString())
            {
                case "space" -> provider.getAsJsonObject("advances").entrySet()
                        .forEach(advance -> widths.put(advance.getKey().codePointAt(0), advance.getValue().getAsInt()));
                case "bitmap" -> measure(widths, provider, textures);
                default ->
                {
                }
            }
        }
        return new NotebookFont(widths);
    }

    private static void measure(Map<Integer, Integer> _widths, JsonObject _provider, Path _textures) throws IOException
    {
        BufferedImage image = ImageIO.read(
                _textures.resolve(_provider.get("file").getAsString().substring(NAMESPACE.length())).toFile());
        List<String> rows = _provider.getAsJsonArray("chars").asList().stream().map(JsonElement::getAsString).toList();
        int height = image.getHeight() / rows.size();
        for (int row = 0; row < rows.size(); row++)
        {
            int width = image.getWidth() / rows.get(row).length();
            for (int column = 0; column < rows.get(row).length(); column++)
            {
                _widths.putIfAbsent((int) rows.get(row).charAt(column),
                        inkWidth(image.getSubimage(column * width, row * height, width, height)) + 1);
            }
        }
    }

    private static int inkWidth(BufferedImage _letter)
    {
        for (int x = _letter.getWidth() - 1; x >= 0; x--)
        {
            for (int y = 0; y < _letter.getHeight(); y++)
            {
                if (_letter.getRGB(x, y) >>> Byte.SIZE * 3 != 0)
                {
                    return x + 1;
                }
            }
        }
        return 0;
    }

    /**
     * Measure a letter.
     *
     * @param _letter the letter
     * @return its width with the empty pixel after it, or empty if the game takes it from its own font
     */
    OptionalInt widthOf(int _letter)
    {
        Integer width = m_widths.get(_letter);
        return width == null ? OptionalInt.empty() : OptionalInt.of(width);
    }
}
