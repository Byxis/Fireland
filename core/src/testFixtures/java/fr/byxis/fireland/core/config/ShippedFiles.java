package fr.byxis.fireland.core.config;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BiFunction;

/**
 * Reads a configuration file with a given content, as if the plugin shipped it. This class contains no test.
 */
public final class ShippedFiles
{
    private ShippedFiles()
    {
    }

    /**
     * Read a file.
     *
     * @param _folder  an empty folder
     * @param _name    the name of the file
     * @param _content its content
     * @param _reader  the code to test
     * @param <T>      what the file becomes
     * @return the read values
     * @throws IOException if the file cannot be written
     */
    public static <T> T read(Path _folder, String _name, String _content, BiFunction<Path, ClassLoader, T> _reader)
            throws IOException
    {
        Path shipped = Files.createDirectories(_folder.resolve("shipped"));
        Files.writeString(shipped.resolve(_name), _content);
        try (URLClassLoader resources = new URLClassLoader(new URL[] {shipped.toUri().toURL()}, null))
        {
            return _reader.apply(_folder.resolve("server"), resources);
        }
    }
}
