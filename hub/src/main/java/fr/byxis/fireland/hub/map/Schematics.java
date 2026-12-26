package fr.byxis.fireland.hub.map;

import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardReader;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Reads and writes the files of the zones. This does not need the main thread.
 */
final class Schematics
{
    private Schematics()
    {
    }

    /**
     * Read a file.
     *
     * @param _file the file
     * @return its content, at the place where it was copied
     * @throws UncheckedIOException if the file is damaged or missing
     */
    static Clipboard read(Path _file)
    {
        try (ClipboardReader reader = format().getReader(Files.newInputStream(_file)))
        {
            return reader.read();
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(_file + " cannot be read", e);
        }
    }

    /**
     * Write a file.
     *
     * @param _clipboard the content
     * @param _file      the file
     * @throws IOException if the disk refuses
     */
    static void write(Clipboard _clipboard, Path _file) throws IOException
    {
        try (ClipboardWriter writer = format().getWriter(Files.newOutputStream(_file)))
        {
            writer.write(_clipboard);
        }
    }

    private static ClipboardFormat format() throws IOException
    {
        ClipboardFormat format = ClipboardFormats.findByAlias("schem");
        if (format == null)
        {
            throw new IOException("WorldEdit does not know the format of the schematics");
        }
        return format;
    }
}
