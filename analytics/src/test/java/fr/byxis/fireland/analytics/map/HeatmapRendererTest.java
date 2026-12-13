package fr.byxis.fireland.analytics.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.analytics.fact.FactPosition;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class HeatmapRendererTest
{
    private static final int CENTER = 50;
    private static final MapArea AREA = new MapArea(0, 100, 0, 100, 1);

    private static Color colorAtTheCenter(List<FactPosition> _positions)
    {
        BufferedImage map = new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB);
        new HeatmapRenderer().draw(map, _positions, AREA);
        assertEquals(Color.BLACK.getRGB(), map.getRGB(0, 0));
        return new Color(map.getRGB(CENTER, CENTER));
    }

    private static List<FactPosition> facts(int _count, int _x)
    {
        return Collections.nCopies(_count, new FactPosition("world", _x, 64, CENTER));
    }

    @Test
    void isBlueForFewFactsAndRedForMany()
    {
        Color cold = colorAtTheCenter(facts(1, CENTER));
        Color hot = colorAtTheCenter(facts(100, CENTER));

        assertTrue(cold.getBlue() > cold.getRed() && cold.getBlue() > 0, cold.toString());
        assertTrue(hot.getRed() > hot.getBlue() && hot.getRed() > 100, hot.toString());
    }

    @Test
    void leavesTheMapUnchangedFarFromTheFacts()
    {
        assertEquals(Color.BLACK, colorAtTheCenter(facts(100, 80)));
        assertEquals(Color.BLACK, colorAtTheCenter(facts(100, 5000)));
        assertEquals(Color.BLACK, colorAtTheCenter(List.of()));
    }
}
