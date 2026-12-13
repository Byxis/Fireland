package fr.byxis.fireland.analytics.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class MapAreaTest
{
    private static final MapArea AREA = new MapArea(-100, 100, -50, 50, 4);

    @Test
    void convertsBlocksIntoPixelsAndBack()
    {
        assertEquals(50, AREA.getWidth());
        assertEquals(25, AREA.getHeight());
        assertEquals(0, AREA.toPixelX(-100));
        assertEquals(0, AREA.toPixelX(-97));
        assertEquals(1, AREA.toPixelX(-96));
        assertEquals(-1, AREA.toPixelX(-101));
        assertEquals(49, AREA.toPixelX(99));
        assertEquals(12, AREA.toPixelY(0));
        assertEquals(-96, AREA.toBlockX(1));
        assertEquals(-46, AREA.toBlockZ(1));
    }

    @Test
    void drawsABlockOnSeveralPixelsWhenZoomed()
    {
        MapArea zoomed = new MapArea(0, 10, 0, 10, 1).withZoom(2);

        assertEquals(20, zoomed.getWidth());
        assertEquals(6, zoomed.toPixelX(3));
        assertEquals(3, zoomed.toBlockX(6));
        assertEquals(3, zoomed.toBlockX(7));
        assertEquals(30.0f, zoomed.toPixels(15));
    }

    @Test
    void extendsTheAreaToFillTheLastPixel()
    {
        MapArea area = new MapArea(0, 10, 0, 9, 4);

        assertEquals(12, area.getMaxX());
        assertEquals(12, area.getMaxZ());
    }

    @Test
    void keepsTheFirstPixelOfAChunkInsideTheImage()
    {
        assertEquals(0, AREA.firstPixelX(-500));
        assertEquals(1, AREA.firstPixelX(-99));
        assertEquals(50, AREA.firstPixelX(500));
        assertEquals(25, AREA.firstPixelY(500));
    }

    @Test
    void recognizesTheZoomOfAnImage()
    {
        assertEquals(100, AREA.matchImage(100, 50).orElseThrow().getWidth());
        assertTrue(AREA.matchImage(100, 25).isEmpty());
        assertTrue(AREA.matchImage(10, 5).isEmpty());
    }

    @Test
    void readsItsSettings()
    {
        YamlConfiguration settings = new YamlConfiguration();
        settings.set("min-x", -100);
        settings.set("max-x", 100);
        settings.set("min-z", -50);
        settings.set("max-z", 50);
        settings.set("blocks-per-pixel", 4);

        assertEquals(50, MapArea.from(settings).getWidth());

        settings.set("blocks-per-pixel", 0);
        assertThrows(IllegalArgumentException.class, () -> MapArea.from(settings));
        settings.set("blocks-per-pixel", 4);
        settings.set("max-x", -100);
        assertThrows(IllegalArgumentException.class, () -> MapArea.from(settings));
    }
}
