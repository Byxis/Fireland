package fr.byxis.fireland.hub.building;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AllowedCommandsTest
{
    private static final Map<String, String> OWNERS = Map.of("/set", "WorldEdit", "brush", "WorldEdit", "shop", "Shops");

    private final AllowedCommands m_commands = new AllowedCommands(
            new BuildSettings("build", "world", Set.of("world"), Set.of("worldedit"), Set.of("build", "msg"), 1, 1),
            label -> Optional.ofNullable(OWNERS.get(label)));

    @ParameterizedTest
    @CsvSource({"/build off, true", "/BUILD, true", "/minecraft:msg Ben hello, true", "//set stone, true", "/brush, true",
            "/shop, false", "/bank, false", "/builder, false", "/, false"})
    void onlyTheListedCommandsAndPluginsAreAllowed(String _line, boolean _isAllowed)
    {
        assertEquals(_isAllowed, m_commands.isAllowed(_line));
    }
}
