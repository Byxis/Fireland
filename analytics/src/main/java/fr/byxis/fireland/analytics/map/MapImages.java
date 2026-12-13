package fr.byxis.fireland.analytics.map;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;

/**
 * The folder that holds the maps and the heatmaps.
 */
public class MapImages
{
    private static final String FORMAT = "png";

    private final Path m_folder;

    /**
     * Open the folder.
     *
     * @param _folder the folder, created by the first write if it does not exist
     */
    public MapImages(Path _folder)
    {
        this.m_folder = _folder;
    }

    /**
     * Tell whether an image exists.
     *
     * @param _fileName the name of the file
     * @return true if the file exists
     */
    public boolean exists(String _fileName)
    {
        return Files.isRegularFile(m_folder.resolve(_fileName));
    }

    /**
     * Read an image.
     *
     * @param _fileName the name of the file
     * @return the image
     * @throws IOException if the file cannot be read or is not an image
     */
    public BufferedImage read(String _fileName) throws IOException
    {
        BufferedImage image = ImageIO.read(m_folder.resolve(_fileName).toFile());
        if (image == null)
        {
            throw new IOException("This file is not an image: " + _fileName);
        }
        return image;
    }

    /**
     * Write an image, or replace it. The image is complete before it takes its name, so a server that stops in the middle
     * never leaves half of a map.
     *
     * @param _fileName the name of the file
     * @param _image    the image
     * @throws IOException if the file cannot be written
     */
    public void write(String _fileName, BufferedImage _image) throws IOException
    {
        Files.createDirectories(m_folder);
        Path draft = m_folder.resolve(_fileName + ".draft");
        try
        {
            ImageIO.write(_image, FORMAT, draft.toFile());
            Files.move(draft, m_folder.resolve(_fileName), StandardCopyOption.REPLACE_EXISTING);
        }
        finally
        {
            Files.deleteIfExists(draft);
        }
    }
}
