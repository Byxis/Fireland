package fr.byxis.fireland.core.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Check that the resource pack has what the menus draw.
 */
class ResourcePackTest
{
    private static final Path ROOT = Path.of("..", "resource-pack", "assets", "fireland");
    private static final Map<MenuFont, Integer> HEIGHTS = Map.of(MenuFont.TILES, 18, MenuFont.BOARDS, 18, MenuFont.SIGNS, 20,
            MenuFont.LETTERS, 24, MenuFont.BLUEPRINTS, 18, MenuFont.STATES, 61);

    private static List<String> filesIn(String _folder) throws IOException
    {
        try (Stream<Path> files = Files.list(ROOT.resolve(_folder)))
        {
            return files.map(file -> _folder + "/" + file.getFileName()).sorted().toList();
        }
    }

    private static List<String> drawings() throws IOException
    {
        return Stream.concat(filesIn("font/menu").stream(), Stream.of("font/menu_panel.json", "font/storage_panel.json")).toList();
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
    @ValueSource(strings = {"menu_text", "menu_digits", "menu_tiles", "menu_boards", "menu_signs", "menu_letters", "menu_blueprints",
        "menu_states"})
    void eachFontWritesAtTheHeightOfItsName(String _folder) throws IOException
    {
        for (String font : filesIn("font/" + _folder))
        {
            int height = Integer.parseInt(font.substring(font.lastIndexOf('/') + 1).replace(".json", ""));
            for (JsonElement provider : ResourcePack.read(font).getAsJsonArray("providers"))
            {
                if (provider.getAsJsonObject().has("ascent"))
                {
                    assertEquals(13 - height, provider.getAsJsonObject().get("ascent").getAsInt(), font);
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(names = {"TILES", "BOARDS", "SIGNS", "LETTERS", "BLUEPRINTS", "STATES"})
    void eachSignIsAsWideAsInTheCode(MenuFont _font) throws IOException
    {
        JsonObject provider = ResourcePack.read("font/" + _font.at(HEIGHTS.get(_font)).value() + ".json")
                .getAsJsonArray("providers").get(0).getAsJsonObject();
        BufferedImage image = ImageIO.read(ResourcePack.texture(provider.get("file").getAsString()).toFile());
        String characters = provider.getAsJsonArray("chars").get(0).getAsString();
        int cell = image.getWidth() / characters.length();
        double scale = provider.get("height").getAsDouble() / image.getHeight();
        for (int index = 0; index < characters.length(); index++)
        {
            int left = index * cell;
            int lastColumn = IntStream.range(0, cell)
                    .filter(x -> IntStream.range(0, image.getHeight()).anyMatch(y -> image.getRGB(left + x, y) >>> 24 != 0))
                    .max().orElseThrow();

            assertEquals(_font.widthOf(characters.substring(index, index + 1)), Math.round((lastColumn + 1) * scale) + 1,
                    _font + " " + index);
        }
    }

    @ParameterizedTest
    @MethodSource("models")
    void eachModelHasItsTextures(String _model)
    {
        JsonObject model = ResourcePack.read(_model);
        Collection<JsonElement> textures = model.has("textures")
                ? model.getAsJsonObject("textures").asMap().values() : List.of();
        for (JsonElement texture : textures)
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
            String reference = model.has("base") ? "base" : "model";
            if (model.has(reference))
            {
                String name = model.get(reference).getAsString().replace("fireland:", "models/");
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
