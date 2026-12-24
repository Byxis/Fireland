package fr.byxis.fireland.nest.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.nest.TestNests;
import java.nio.file.Path;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class NestSettingsTest
{
    private static YamlConfiguration shipped()
    {
        return YamlConfiguration.loadConfiguration(Path.of("../src/main/resources/config.yml").toFile());
    }

    @Test
    void theShippedValuesAreThoseOfTheRfc()
    {
        assertEquals(TestNests.SETTINGS, NestSettings.read(shipped().getConfigurationSection("nest")));
    }

    @Test
    void anOldFileOfTheServerUsesTheShippedValues()
    {
        YamlConfiguration old = new YamlConfiguration();
        old.setDefaults(shipped());

        assertEquals(TestNests.SETTINGS, NestSettings.read(old.getConfigurationSection("nest")));
    }

    @Test
    void refusesWrongValuesAndListsThemAll()
    {
        YamlConfiguration file = shipped();
        file.set("nest.hall-limit", "soon");
        file.set("nest.size-factors", List.of(1, 0));

        String message = assertThrows(IllegalArgumentException.class,
                () -> NestSettings.read(file.getConfigurationSection("nest"))).getMessage();

        assertTrue(message.contains("hall-limit") && message.contains("size-factors"), message);
    }
}
