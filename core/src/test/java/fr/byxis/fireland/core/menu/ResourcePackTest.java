package fr.byxis.fireland.core.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Check that the resource pack has what the menus draw.
 */
class ResourcePackTest
{
    private static final Path ROOT = Path.of("..", "resource-pack", "assets", "fireland");

    private static List<String> filesIn(String _folder) throws IOException
    {
        try (Stream<Path> files = Files.list(ROOT.resolve(_folder)))
        {
            return files.map(file -> _folder + "/" + file.getFileName()).sorted().toList();
        }
    }

    private static List<String> drawings() throws IOException
    {
        return Stream.concat(filesIn("font/menu").stream(), Stream.of("font/menu_panel.json")).toList();
    }

    private static List<String> models() throws IOException
    {
        return filesIn("models/item/menu");
    }

    @ParameterizedTest
    @MethodSource("drawings")
    void eachDrawingHasTheSizeOfTheCode(String _font) throws IOException
    {
        for (JsonElement provider : ResourcePack.read(_font).getAsJsonArray("providers"))
        {
            JsonObject drawing = provider.getAsJsonObject();
            BufferedImage image = ImageIO.read(ResourcePack.texture(drawing.get("file").getAsString()).toFile());
            int lastColumn = IntStream.range(0, image.getWidth())
                    .filter(x -> IntStream.range(0, image.getHeight()).anyMatch(y -> image.getRGB(x, y) >>> 24 != 0))
                    .max().orElseThrow();

            assertEquals(image.getHeight(), drawing.get("height").getAsInt());
            assertEquals(DrawnTitle.ADVANCE, lastColumn + 2);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"menu_text", "menu_digits"})
    void eachFontWritesAtTheHeightOfItsName(String _folder) throws IOException
    {
        for (String font : filesIn("font/" + _folder))
        {
            int height = Integer.parseInt(font.substring(font.lastIndexOf('/') + 1).replace(".json", ""));
            for (JsonElement provider : ResourcePack.read(font).getAsJsonArray("providers"))
            {
                assertEquals(13 - height, provider.getAsJsonObject().get("ascent").getAsInt(), font);
            }
        }
    }

    @ParameterizedTest
    @MethodSource("models")
    void eachModelHasItsTextures(String _model)
    {
        for (JsonElement texture : ResourcePack.read(_model).getAsJsonObject("textures").asMap().values())
        {
            assertTrue(Files.exists(Path.of(ResourcePack.texture(texture.getAsString()) + ".png")), texture.toString());
        }
    }

    @Test
    void eachItemHasItsModel() throws IOException
    {
        for (String item : filesIn("items/menu"))
        {
            JsonObject model = ResourcePack.read(item).getAsJsonObject("model");
            if (model.has("model"))
            {
                String name = model.get("model").getAsString().replace("fireland:", "models/");
                assertTrue(Files.exists(ROOT.resolve(name + ".json")), item);
            }
        }
    }

    @Test
    void theSpacesMoveByTheirDistance()
    {
        JsonObject advances = ResourcePack.read("font/space.json").getAsJsonArray("providers").get(0).getAsJsonObject()
                .getAsJsonObject("advances");

        for (int distance = -255; distance <= 255; distance++)
        {
            String spaces = ((TextComponent) TitleSpace.move(distance)).content();
            assertEquals(distance, spaces.chars()
                    .map(space -> advances.get(Character.toString(space)).getAsInt()).sum());
        }
    }
}
