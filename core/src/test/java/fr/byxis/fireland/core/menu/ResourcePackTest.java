package fr.byxis.fireland.core.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Check that the resource pack has what the menus draw.
 */
class ResourcePackTest
{
    private static final Path PACK = Path.of("..", "resource-pack", "assets", "fireland");

    private static JsonObject read(String _file) throws IOException
    {
        return new Gson().fromJson(Files.readString(PACK.resolve(_file)), JsonObject.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6})
    void eachNumberOfRowsHasItsPanel(int _rows) throws IOException
    {
        JsonObject panel = read("font/menu_panel.json").getAsJsonArray("providers").get(_rows - 1).getAsJsonObject();
        String name = panel.get("file").getAsString().replace("fireland:", "textures/");
        BufferedImage image = ImageIO.read(PACK.resolve(name).toFile());
        int lastColumn = IntStream.range(0, image.getWidth())
                .filter(x -> IntStream.range(0, image.getHeight()).anyMatch(y -> image.getRGB(x, y) >>> 24 != 0))
                .max().orElseThrow();

        TextComponent drawing = (TextComponent) MenuPanel.of(Component.empty(), _rows).children().get(1);

        assertEquals(panel.getAsJsonArray("chars").get(0).getAsString(), drawing.content());
        assertEquals(image.getHeight(), panel.get("height").getAsInt());
        assertEquals(MenuPanel.ADVANCE, lastColumn + 2);
    }

    @ParameterizedTest
    @EnumSource(MenuModel.class)
    void eachButtonHasItsModel(MenuModel _model)
    {
        assertTrue(Files.exists(PACK.resolve("items/" + _model.key().getKey() + ".json")));
    }

    @Test
    void theSpacesMoveByTheirDistance() throws IOException
    {
        JsonObject advances = read("font/space.json").getAsJsonArray("providers").get(0).getAsJsonObject()
                .getAsJsonObject("advances");

        for (int distance = -255; distance <= 255; distance++)
        {
            String spaces = ((TextComponent) TitleSpace.move(distance)).content();
            assertEquals(distance, spaces.chars()
                    .map(space -> advances.get(Character.toString(space)).getAsInt()).sum());
        }
    }
}
