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
 * @param closedWorlds   the names of the worlds of the real map, where nobody builds outside a maintenance
 * @param plugins        the plugins whose commands are allowed in the mode, in lower case
 * @param commands       the other commands allowed in the mode, without slash and in lower case
 * @param operationLimit the most blocks that one operation of WorldEdit changes while somebody plays
 */
public record BuildSettings(String world, Set<String> closedWorlds, Set<String> plugins, Set<String> commands,
                            int operationLimit)
{
    /** The name of the file. */
    public static final String FILE = "build.yml";

    private static final String WORLD = "world";
    private static final String CLOSED_WORLDS = "closed-worlds";
    private static final String PLUGINS = "allowed-plugins";
    private static final String COMMANDS = "allowed-commands";
    private static final String OPERATION_LIMIT = "operation-limit";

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
        file.allowOnly(WORLD, CLOSED_WORLDS, PLUGINS, COMMANDS, OPERATION_LIMIT);
        String world = file.requiredText(WORLD);
        List<String> closed = file.texts(CLOSED_WORLDS);
        file.check(!closed.contains(world), CLOSED_WORLDS, "the world of the builders cannot be closed");
        return new BuildSettings(world, Set.copyOf(closed), lowerCase(file.texts(PLUGINS)),
                lowerCase(file.texts(COMMANDS)), file.number(OPERATION_LIMIT, 1));
    }

    private static Set<String> lowerCase(List<String> _names)
    {
        return _names.stream().map(name -> name.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
    }
}
