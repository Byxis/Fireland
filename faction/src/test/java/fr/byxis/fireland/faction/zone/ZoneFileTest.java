package fr.byxis.fireland.faction.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.place.BlockPlace;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ZoneFileTest
{
    private static final BlockPlace CENTER = new BlockPlace("world", -12, 64, 30);

    @TempDir
    private Path m_folder;

    private ZoneFile load()
    {
        return ZoneFile.load(m_folder, getClass().getClassLoader());
    }

    @Test
    void theShippedFileHasTheDecidedValues()
    {
        ZoneFile file = load();
        file.create("main-harbor", CENTER, 7);
        Zone zone = file.find("main-harbor").orElseThrow();

        assertEquals(new ZoneSettings(new CaptureSchedule(18, 20), 10, 50, 15, Duration.ofHours(1)), file.settings());
        assertEquals(7, zone.value(ZoneValue.RADIUS));
        assertEquals(300, zone.captureSeconds());
        assertEquals(Duration.ofHours(1), zone.protection());
        assertEquals(Duration.ofDays(7), zone.duration());
        assertEquals(List.of(500, 2000, 20, 500), List.of(zone.value(ZoneValue.DAILY_MONEY),
                zone.value(ZoneValue.FINAL_MONEY), zone.value(ZoneValue.FINAL_TOKENS), zone.value(ZoneValue.TRAVEL_PRICE)));
    }

    @Test
    void whatTheStaffWritesIsReadAgain() throws IOException
    {
        ZoneFile file = load();
        file.create("harbor", CENTER, 5);
        file.create("tower", new BlockPlace("essaim", 0, -61, 0), 3);
        file.put(file.find("harbor").orElseThrow().with(ZoneValue.DAILY_MONEY, 900)
                .withArrival(new BlockPlace("world", 1, 2, 3)));
        file.remove("tower");

        ZoneFile again = load();
        assertEquals(file.all(), again.all());
        assertEquals(1, again.all().size());
        Zone harbor = again.find("harbor").orElseThrow();
        assertEquals(CENTER, harbor.center());
        assertEquals(Optional.of(new BlockPlace("world", 1, 2, 3)), harbor.arrival());
        assertEquals(900, harbor.value(ZoneValue.DAILY_MONEY));
        assertTrue(Files.readString(m_folder.resolve("zones.yml")).contains("# The capture zones."));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "closes: 20 | closes: 18 | schedule.closes must be at least 19",
            "radius: 5 | radius: 0 | new-zone.radius must be at least 1",
            "near-blocks: 50 | near: 50 | near is unknown",
            "zones: {} | zones: { Port: {} } | zones.Port must be made of small letters, digits and dashes",
            "zones: {} | zones: { port: {} } | zones.port.center is missing, or is not a group of values"
    })
    void aMistakeStopsTheStart(String _value, String _mistake, String _message) throws IOException
    {
        load();
        Path path = m_folder.resolve("zones.yml");
        Files.writeString(path, Files.readString(path).replace(_value, _mistake));

        assertEquals("zones.yml: " + _message,
                assertThrows(IllegalStateException.class, this::load).getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "Harbor", "main harbor", "a.b", "-harbor", "abcdefghijklmnopqrstuvwxyz1234567"})
    void aNameThatTheFileCannotHoldIsRefused(String _id)
    {
        assertFalse(ZoneFile.isValidId(_id));
    }

    @Test
    void thePlayersReadANameWithoutDash()
    {
        ZoneFile file = load();
        file.create("main-harbor", CENTER, 5);

        assertEquals("Main harbor", file.find("main-harbor").orElseThrow().name());
    }
}
