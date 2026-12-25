package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.hub.landmark.LootLink;
import fr.byxis.fireland.hub.landmark.LootLinks;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.bukkit.World;

/**
 * Copies the links of the loot chests of a place, because they are not in the blocks. They are kept in a file beside the one of
 * the blocks, with one link on each line.
 */
class LootCopy
{
    private static final String EXTENSION = ".loot";
    private static final String BLOCKS = ".schem";
    private static final String SPACE = " ";
    private static final int PARTS = 4;
    private static final int TABLE = 3;

    private final LootLinks m_links;

    /**
     * Create the copy.
     *
     * @param _links the links of the server
     */
    LootCopy(LootLinks _links)
    {
        this.m_links = _links;
    }

    /**
     * Get the file of the links.
     *
     * @param _blocks the file of the blocks
     * @return the file beside it, which may not exist
     */
    static Path fileOf(Path _blocks)
    {
        return _blocks.resolveSibling(_blocks.getFileName().toString().replace(BLOCKS, EXTENSION));
    }

    /**
     * Read the links of a file.
     *
     * @param _blocks the file of the blocks
     * @return the links, or nothing if there is no file
     */
    static Set<LootLink> read(Path _blocks)
    {
        Path file = fileOf(_blocks);
        if (!Files.exists(file))
        {
            return Set.of();
        }
        try
        {
            return Files.readAllLines(file).stream().map(LootCopy::parse).collect(Collectors.toUnmodifiableSet());
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(file + " cannot be read", e);
        }
    }

    private static LootLink parse(String _line)
    {
        String[] parts = _line.split(SPACE, PARTS);
        return new LootLink(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), parts[TABLE]);
    }

    /**
     * Write the links of a file.
     *
     * @param _blocks the file of the blocks
     * @param _links  the links
     */
    static void write(Path _blocks, Set<LootLink> _links)
    {
        ZoneFiles.replace(fileOf(_blocks), file -> Files.write(file, _links.stream().map(link ->
                String.join(SPACE, String.valueOf(link.x()), String.valueOf(link.y()), String.valueOf(link.z()), link.table()))
                .sorted().toList()));
    }

    /**
     * Get the links of a place. Call it on the main thread.
     *
     * @param _world the world
     * @param _area  the place
     * @return the links
     */
    Set<LootLink> in(World _world, Area _area)
    {
        return m_links.in(_world.getName()).stream().filter(link -> _area.contains(link.x(), link.z()))
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Change the links of a place, once its blocks are there. A block that cannot give loot is never linked. Call it on the
     * main thread.
     *
     * @param _world   the world
     * @param _area    the place
     * @param _wanted  the links of the file
     * @param _isExact whether the chests that are not in the file lose their link
     */
    void write(World _world, Area _area, Set<LootLink> _wanted, boolean _isExact)
    {
        Set<LootLink> now = in(_world, _area);
        Set<LootLink> next = new HashSet<>(_wanted);
        if (!_isExact)
        {
            now.stream().filter(link -> _wanted.stream().noneMatch(link::isSameChest)).forEach(next::add);
        }
        next.removeIf(link -> !m_links.isLinkable(_world.getBlockAt(link.x(), link.y(), link.z()).getType()));
        Set<LootLink> added = without(next, now::contains);
        Set<LootLink> removed = without(now, next::contains);
        if (!added.isEmpty() || !removed.isEmpty())
        {
            m_links.change(_world.getName(), added, removed);
        }
    }

    private static Set<LootLink> without(Set<LootLink> _links, Predicate<LootLink> _isKnown)
    {
        return _links.stream().filter(Predicate.not(_isKnown)).collect(Collectors.toUnmodifiableSet());
    }
}
