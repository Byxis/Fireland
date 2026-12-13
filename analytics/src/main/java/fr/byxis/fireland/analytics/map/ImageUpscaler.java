package fr.byxis.fireland.analytics.map;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Optional;

/**
 * Enlarge map images without blurring them: each pixel becomes a square of identical pixels.
 */
public class ImageUpscaler
{
    /**
     * Enlarge an image.
     *
     * @param _source the image to enlarge
     * @param _factor how many times wider and higher the result is
     * @return the enlarged image, or empty if it would be larger than {@link MapArea#MAX_IMAGE_SIDE}
     */
    public Optional<BufferedImage> upscale(BufferedImage _source, int _factor)
    {
        int width = _source.getWidth() * _factor;
        int height = _source.getHeight() * _factor;
        if (Math.max(width, height) > MapArea.MAX_IMAGE_SIDE)
        {
            return Optional.empty();
        }

        BufferedImage enlarged = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = enlarged.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        graphics.drawImage(_source, 0, 0, width, height, null);
        graphics.dispose();
        return Optional.of(enlarged);
    }
}
