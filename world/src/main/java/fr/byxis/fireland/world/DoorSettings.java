package fr.byxis.fireland.world;

import fr.byxis.fireland.common.config.FileSection;
import fr.byxis.fireland.world.door.Pass;
import fr.byxis.fireland.world.door.Reader;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.block.Block;

/**
 * The values of {@code doors.yml}.
 *
 * @param worlds  the names of the worlds where the readers work
 * @param readers what each kind of block asks for
 */
public record DoorSettings(Set<String> worlds, Map<Material, Reader> readers)
{
    /** The name of the file. */
    public static final String FILE = "doors.yml";

    private static final String WORLDS = "worlds";
    private static final String READERS = "readers";
    private static final String PASS = "pass";
    private static final String SHOP = "shop";
    private static final String SECONDS = "seconds";

    /**
     * Copy the collections.
     */
    public DoorSettings
    {
        worlds = Set.copyOf(worlds);
        readers = Map.copyOf(readers);
    }

    /**
     * Read the file, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @param _isItem    tells if the catalog has an item
     * @return the settings
     * @throws IllegalStateException if a value is wrong
     */
    public static DoorSettings load(Path _folder, ClassLoader _resources, Predicate<String> _isItem)
    {
        FileSection file = FileSection.loadAsWritten(_folder, FILE, _resources);
        file.allowOnly(WORLDS, READERS);
        return new DoorSettings(Set.copyOf(file.texts(WORLDS)), readReaders(file.section(READERS), _isItem));
    }

    /**
     * Find what a block asks for.
     *
     * @param _block the block
     * @return the reader, or empty if the block is not one
     */
    public Optional<Reader> readerAt(Block _block)
    {
        return worlds.contains(_block.getWorld().getName())
                ? Optional.ofNullable(readers.get(_block.getType()))
                : Optional.empty();
    }

    /**
     * Tell if an item opens one of the readers.
     *
     * @param _item the identifier of the item
     * @return whether it is a pass
     */
    public boolean isPass(String _item)
    {
        return readers.values().stream().flatMap(reader -> reader.pass().stream())
                .anyMatch(pass -> pass.item().equals(_item));
    }

    private static Map<Material, Reader> readReaders(FileSection _section, Predicate<String> _isItem)
    {
        Map<Material, Reader> readers = new EnumMap<>(Material.class);
        for (String name : _section.keys())
        {
            Material block = Material.getMaterial(name);
            _section.check(block != null && block.isBlock(), name, "is not a block");
            readers.put(block, readReader(_section.section(name), _isItem));
        }
        return readers;
    }

    private static Reader readReader(FileSection _section, Predicate<String> _isItem)
    {
        _section.allowOnly(PASS, SHOP, SECONDS);
        Optional<String> item = _section.text(PASS);
        item.ifPresent(id -> _section.check(_isItem.test(id), PASS, "is " + id + ", which is not in items.yml"));
        _section.check(item.isPresent() || _section.text(SHOP).isEmpty(), SHOP, "needs a pass");
        return new Reader(item.map(id -> new Pass(id, _section.requiredText(SHOP))), _section.number(SECONDS, 1));
    }
}
