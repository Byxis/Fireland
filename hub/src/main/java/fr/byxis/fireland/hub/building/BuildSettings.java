package fr.byxis.fireland.hub.building;

import fr.byxis.fireland.common.config.FileSection;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The values of {@code build.yml}.
 *
 * @param world          the name of the world of the builders
 * @param map            the name of the world of the real map, which receives the updates
 * @param closedWorlds   the names of the worlds of the real map, where nobody builds outside a maintenance
 * @param plugins        the plugins whose commands are allowed in the mode, in lower case
 * @param commands       the other commands allowed in the mode, without slash and in lower case
 * @param operationLimit the most blocks that one operation of WorldEdit changes while somebody plays
 * @param zoneLimit      the longest side of a zone, in blocks
 */
public record BuildSettings(String world, String map, Set<String> closedWorlds, Set<String> plugins,
                            Set<String> commands, int operationLimit, int zoneLimit)
{
    /** The name of the file. */
    public static final String FILE = "build.yml";

    private static final String WORLD = "world";
    private static final String MAP = "map";
    private static final String CLOSED_WORLDS = "closed-worlds";
    private static final String PLUGINS = "allowed-plugins";
    private static final String COMMANDS = "allowed-commands";
    private static final String OPERATION_LIMIT = "operation-limit";
    private static final String ZONE_LIMIT = "zone-limit";

    /**
     * Copy the collections.
     */
    public BuildSettings
    {
        closedWorlds = Set.copyOf(closedWorlds);
        plugins = Set.copyOf(plugins);
        commands = Set.copyOf(commands);
    }

    /**
     * Read the file, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the settings
     * @throws IllegalStateException if a value is wrong
     */
    public static BuildSettings load(Path _folder, ClassLoader _resources)
    {
        FileSection file = FileSection.loadAsWritten(_folder, FILE, _resources);
        file.allowOnly(WORLD, MAP, CLOSED_WORLDS, PLUGINS, COMMANDS, OPERATION_LIMIT, ZONE_LIMIT);
        String world = file.requiredText(WORLD);
        List<String> closed = file.texts(CLOSED_WORLDS);
        file.check(!closed.contains(world), CLOSED_WORLDS, "the world of the builders cannot be closed");
        String map = file.requiredText(MAP);
        file.check(closed.contains(map), MAP, "must be one of the closed worlds");
        return new BuildSettings(world, map, Set.copyOf(closed), lowerCase(file.texts(PLUGINS)),
                lowerCase(file.texts(COMMANDS)), file.number(OPERATION_LIMIT, 1), file.number(ZONE_LIMIT, 1));
    }

    private static Set<String> lowerCase(List<String> _names)
    {
        return _names.stream().map(name -> name.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
    }
}
