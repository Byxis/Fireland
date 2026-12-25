package fr.byxis.fireland.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.core.config.ShippedFiles;
import fr.byxis.fireland.world.respawn.Arrival;
import fr.byxis.fireland.world.respawn.Side;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SafeZoneSettingsTest
{
    private static final String VALID = """
            worlds: [world]
            protection-seconds: 30
            zones:
              safe-zone_harbor: { arrival: { world: world, x: 1.5, y: 64, z: -2, yaw: 90, pitch: -10 } }
              safe-zone_camp: { nation: outcasts, arrival: { world: islands, x: 3, y: 65, z: 4 } }
            bases:
              state: { world: world, x: 10, y: 60, z: 10 }
              outcasts: { world: world, x: 20, y: 60, z: 20 }
              neutral: { world: world, x: 30, y: 60, z: 30 }
            first-join: { world: tutorial, x: 0.5, y: -51, z: -0.5 }
            """;

    @TempDir
    private Path m_folder;

    private SafeZoneSettings load(String _content) throws IOException
    {
        return ShippedFiles.read(m_folder, SafeZoneSettings.FILE, _content, SafeZoneSettings::load);
    }

    @Test
    void readsEveryValue() throws IOException
    {
        SafeZoneSettings settings = load(VALID);

        assertEquals(new SafeZoneSettings(Set.of("world"), Duration.ofSeconds(30), Map.of(
                "safe-zone_harbor", new Arrival(Side.NEUTRAL, new Place("world", 1.5, 64, -2, 90, -10)),
                "safe-zone_camp", new Arrival(Side.OUTCASTS, new Place("islands", 3, 65, 4, 0, 0))),
                Map.of(Side.STATE, new Place("world", 10, 60, 10, 0, 0),
                        Side.OUTCASTS, new Place("world", 20, 60, 20, 0, 0),
                        Side.NEUTRAL, new Place("world", 30, 60, 30, 0, 0)),
                new Place("tutorial", 0.5, -51, -0.5, 0, 0)), settings);
        assertEquals(Set.of("world", "islands", "tutorial"), settings.allWorlds());
    }

    @Test
    void theShippedFileIsValid()
    {
        SafeZoneSettings settings = SafeZoneSettings.load(m_folder, getClass().getClassLoader());

        assertEquals(Set.of(Side.values()), settings.bases().keySet());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            protection-seconds: 30 | protection-seconds: 0 | protection-seconds
            worlds: [world]        | worlds: world         | worlds
            safe-zone_harbor       | harbor                | zones.harbor
            safe-zone_harbor       | safe-zone_Harbor      | zones.safe-zone_Harbor
            nation: outcasts       | nation: pirates       | zones.safe-zone_camp.nation
            nation: outcasts       | nations: outcasts     | zones.safe-zone_camp.nations
            x: 1.5                 | x: far                | zones.safe-zone_harbor.arrival.x
            y: 64,                 | ''                    | zones.safe-zone_harbor.arrival.y
            yaw: 90                | yaw: 181              | zones.safe-zone_harbor.arrival.yaw
            pitch: -10             | pitch: -91            | zones.safe-zone_harbor.arrival.pitch
            neutral:               | free:                 | bases.free
            first-join:            | first:                | first
            world: tutorial,       | ''                    | first-join.world
            """)
    void refusesAMistakeAndNamesIt(String _right, String _wrong, String _expected)
    {
        Exception error = assertThrows(IllegalStateException.class, () -> load(VALID.replace(_right, _wrong)));

        assertTrue(error.getMessage().startsWith("safe-zones.yml: " + _expected), error.getMessage());
    }

    @Test
    void refusesAMissingBase()
    {
        String incomplete = VALID.replace("  neutral: { world: world, x: 30, y: 60, z: 30 }\n", "");

        Exception error = assertThrows(IllegalStateException.class, () -> load(incomplete));

        assertTrue(error.getMessage().startsWith("safe-zones.yml: bases.neutral"), error.getMessage());
    }
}
