package fr.byxis.fireland.hub.restart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.config.ConfigurationFile;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RestartSettingsTest
{
    private static RestartSettings read(Object _moments)
    {
        YamlConfiguration file = new YamlConfiguration();
        file.set("restart.announced-at", _moments);
        return RestartSettings.from(file);
    }

    @Test
    void readsTheShippedFile(@TempDir Path _folder)
    {
        RestartSettings settings = RestartSettings.from(
                ConfigurationFile.load(_folder, "hub.yml", getClass().getClassLoader()));

        assertEquals(List.of(Duration.ofMinutes(10), Duration.ofMinutes(5), Duration.ofMinutes(1), Duration.ofSeconds(15)),
                settings.announcedAt());
    }

    @Test
    void acceptsARestartWithoutAnnouncement()
    {
        assertTrue(read(List.of()).announcedAt().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ten", "60"})
    void refusesAText(String _moment)
    {
        assertThrows(IllegalStateException.class, () -> read(List.of(_moment)));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -60})
    void refusesANumberThatIsNotPositive(int _moment)
    {
        assertThrows(IllegalStateException.class, () -> read(List.of(_moment)));
    }

    @Test
    void refusesAValueThatIsNotAList()
    {
        assertTrue(assertThrows(IllegalStateException.class, () -> read(60)).getMessage().contains("hub.yml"));
    }
}
