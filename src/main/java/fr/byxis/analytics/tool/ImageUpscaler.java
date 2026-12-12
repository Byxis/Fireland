package fr.byxis.analytics.tool;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Enlarge map images without blurring them: each pixel becomes a square of identical pixels.
 */
public class ImageUpscaler
{
    /**
     * Enlarge an image and save the result in another file.
     *
     * @param _input  the image to enlarge
     * @param _output where the enlarged PNG is written
     * @param _factor how many times wider and higher the result is
     * @return false if the result would be larger than {@link MapArea#MAX_IMAGE_SIDE}, in which case nothing is written
     * @throws IOException if the image cannot be read or the result cannot be written
     */
    public boolean upscale(File _input, File _output, int _factor) throws IOException
    {
        BufferedImage source = ImageIO.read(_input);
        if (source == null)
        {
            throw new IOException("Unreadable image: " + _input.getAbsolutePath());
        }
        int width = source.getWidth() * _factor;
        int height = source.getHeight() * _factor;
        if (Math.max(width, height) > MapArea.MAX_IMAGE_SIDE)
        {
            return false;
        }

        BufferedImage enlarged = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = enlarged.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        graphics.drawImage(source, 0, 0, width, height, null);
        graphics.dispose();
        ImageIO.write(enlarged, "png", _output);
        return true;
    }
}
