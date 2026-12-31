package fr.byxis.fireland.faction.bunker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Remembers in the world which schematic stands at a place. It is saved with the blocks, so after a crash it still tells the
 * truth about them.
 */
final class SiteMark
{
    private static final NamespacedKey KEY = new NamespacedKey("fireland", "bunker");

    private SiteMark()
    {
    }

    /**
     * Tell whether a schematic already stands at a place. A file that was replaced since then is another schematic.
     *
     * @param _corner the place
     * @param _file   the schematic
     * @param _color  the color of the faction
     * @return true if there is nothing to paste
     * @throws IOException if the file cannot be read
     */
    static boolean isBuilt(Location _corner, Path _file, DyeColor _color) throws IOException
    {
        return nameOf(_file, _color).equals(dataOf(_corner).get(KEY, PersistentDataType.STRING));
    }

    /**
     * Remember that a schematic was pasted.
     *
     * @param _corner the place
     * @param _file   the schematic
     * @param _color  the color of the faction
     * @throws IOException if the file cannot be read
     */
    static void write(Location _corner, Path _file, DyeColor _color) throws IOException
    {
        dataOf(_corner).set(KEY, PersistentDataType.STRING, nameOf(_file, _color));
    }

    /**
     * Forget what stands at a place, before its blocks change.
     *
     * @param _corner the place
     */
    static void remove(Location _corner)
    {
        dataOf(_corner).remove(KEY);
    }

    private static PersistentDataContainer dataOf(Location _corner)
    {
        return _corner.getChunk().getPersistentDataContainer();
    }

    private static String nameOf(Path _file, DyeColor _color) throws IOException
    {
        return _file.getFileName() + " " + Files.size(_file) + " " + Files.getLastModifiedTime(_file).toMillis() + " "
                + _color;
    }
}
