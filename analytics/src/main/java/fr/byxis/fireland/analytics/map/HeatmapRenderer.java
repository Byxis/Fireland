package fr.byxis.fireland.analytics.map;

import fr.byxis.fireland.analytics.fact.FactPosition;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Draw the heatmaps of the facts over a scanned map.
 *
 * <p>A heatmap is built in three steps. Each fact adds a small, very transparent white blur to a layer,
 * so the opacity of a pixel grows with the number of facts around it. That opacity is then turned into
 * a color, from blue for few facts to red for many. Finally the colored layer is blended over the map.</p>
 */
public class HeatmapRenderer
{
    private static final float POINT_RADIUS_BLOCKS = 15.0f;
    private static final float MIN_POINT_RADIUS = 3.0f;
    private static final float POINT_OPACITY = 0.1f;
    private static final float[] POINT_FRACTIONS = {0.0f, 1.0f};
    private static final Color[] POINT_COLORS = {new Color(1.0f, 1.0f, 1.0f, POINT_OPACITY), new Color(1.0f, 1.0f, 1.0f, 0.0f)};
    private static final float OVERLAY_OPACITY = 0.7f;
    private static final int MAX_HEAT_ALPHA = 200;
    private static final float COLDEST_HUE = 0.7f;

    /**
     * Draw the facts over a map. The given image is changed.
     *
     * @param _map       the scanned map
     * @param _positions where the facts happened. The ones outside the map are ignored
     * @param _area      the area shown by the map, at its zoom
     */
    public void draw(BufferedImage _map, List<FactPosition> _positions, MapArea _area)
    {
        BufferedImage heatLayer = new BufferedImage(_map.getWidth(), _map.getHeight(), BufferedImage.TYPE_INT_ARGB);
        drawHeatPoints(heatLayer, _positions, _area);
        colorize(heatLayer);
        blend(_map, heatLayer);
    }

    private static void drawHeatPoints(BufferedImage _layer, List<FactPosition> _positions, MapArea _area)
    {
        Graphics2D graphics = _layer.createGraphics();
        float radius = Math.max(MIN_POINT_RADIUS, _area.toPixels(POINT_RADIUS_BLOCKS));
        int size = (int) Math.ceil(radius * 2);
        for (FactPosition position : _positions)
        {
            int px = _area.toPixelX(position.x());
            int py = _area.toPixelY(position.z());
            if (px >= 0 && px < _layer.getWidth() && py >= 0 && py < _layer.getHeight())
            {
                graphics.setPaint(new RadialGradientPaint(px, py, radius, POINT_FRACTIONS, POINT_COLORS));
                graphics.fillOval((int) Math.floor(px - radius), (int) Math.floor(py - radius), size, size);
            }
        }
        graphics.dispose();
    }

    private static void colorize(BufferedImage _heatLayer)
    {
        for (int x = 0; x < _heatLayer.getWidth(); x++)
        {
            for (int y = 0; y < _heatLayer.getHeight(); y++)
            {
                int heat = _heatLayer.getRGB(x, y) >>> 24;
                if (heat > 0)
                {
                    _heatLayer.setRGB(x, y, heatColor(heat));
                }
            }
        }
    }

    private static int heatColor(int _heat)
    {
        float hue = (1.0f - _heat / 255.0f) * COLDEST_HUE;
        int rgb = Color.HSBtoRGB(hue, 1.0f, 1.0f) & 0x00FFFFFF;
        int alpha = Math.min(MAX_HEAT_ALPHA, _heat * 2);
        return alpha << 24 | rgb;
    }

    private static void blend(BufferedImage _base, BufferedImage _overlay)
    {
        Graphics2D graphics = _base.createGraphics();
        graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, OVERLAY_OPACITY));
        graphics.drawImage(_overlay, 0, 0, null);
        graphics.dispose();
    }
}
