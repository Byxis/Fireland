package fr.byxis.fireland.analytics.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MapImagesTest
{
    @TempDir
    private Path m_folder;

    private static BufferedImage square(int _side, Color _color)
    {
        BufferedImage image = new BufferedImage(_side, _side, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(_color);
        graphics.fillRect(0, 0, _side, _side);
        graphics.dispose();
        return image;
    }

    @Test
    void replacesAnImageWithoutLeavingAnythingElse() throws IOException
    {
        Path folder = m_folder.resolve("new");
        MapImages images = new MapImages(folder);
        assertFalse(images.exists("map.png"));

        images.write("map.png", square(2, Color.RED));
        images.write("map.png", square(2, Color.GREEN));

        assertTrue(images.exists("map.png"));
        assertEquals(Color.GREEN.getRGB(), images.read("map.png").getRGB(0, 0));
        try (Stream<Path> files = Files.list(folder))
        {
            assertEquals(1, files.count());
        }
    }

    @Test
    void refusesAFileThatIsNotAnImage() throws IOException
    {
        Files.writeString(m_folder.resolve("map.png"), "text");

        assertThrows(IOException.class, () -> new MapImages(m_folder).read("map.png"));
    }

    @Test
    void namesTheFilesOfALayer()
    {
        MapLayer layer = new MapLayer("world", "surface");

        assertEquals("map_world_surface.png", layer.mapFileName());
        assertEquals("map_world_surface_x2.png", layer.upscaled(2).mapFileName());
        assertEquals("heatmap_world_surface_death.png", layer.heatmapFileName("death"));
    }

    @Test
    void refusesALayerNameThatContainsAPath()
    {
        assertTrue(MapLayer.isValidName("surface-2_x4"));
        for (String name : List.of("..", "../secret", "a/b", "a\\b", "", "a.b"))
        {
            assertFalse(MapLayer.isValidName(name), name);
            assertThrows(IllegalArgumentException.class, () -> new MapLayer("world", name));
        }
    }

    @Test
    void enlargesEachPixelIntoASquare()
    {
        BufferedImage source = square(2, Color.RED);
        source.setRGB(1, 0, Color.BLUE.getRGB());

        BufferedImage enlarged = new ImageUpscaler().upscale(source, 4).orElseThrow();

        assertEquals(8, enlarged.getWidth());
        assertEquals(Color.RED.getRGB(), enlarged.getRGB(3, 3));
        assertEquals(Color.BLUE.getRGB(), enlarged.getRGB(4, 0));
        assertEquals(Color.BLUE.getRGB(), enlarged.getRGB(7, 3));
        assertEquals(Color.RED.getRGB(), enlarged.getRGB(7, 4));
    }

    @Test
    void refusesAnImageAboveTheMaximumSize()
    {
        BufferedImage wide = new BufferedImage(MapArea.MAX_IMAGE_SIDE / 2 + 1, 1, BufferedImage.TYPE_INT_RGB);

        assertTrue(new ImageUpscaler().upscale(wide, 2).isEmpty());
    }
}
