package fr.byxis.fireland.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.core.config.ShippedFiles;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.world.heliport.Destination;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class HeliportSettingsTest
{
    private static final String VALID = """
            travel-seconds: 15
            destinations:
              south:
                name: { fr: Sud, en: South }
                place: { world: islands, x: 1.5, y: 80, z: -3 }
                price: 500
                icon: { item: PAPER, model-data: 200 }
                slots: [48, 49]
            """;

    @TempDir
    private Path m_folder;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private HeliportSettings load(String _content) throws IOException
    {
        return ShippedFiles.read(m_folder, HeliportSettings.FILE, _content, HeliportSettings::load);
    }

    @Test
    void readsEveryValue() throws IOException
    {
        HeliportSettings settings = load(VALID);

        assertEquals(new HeliportSettings(15, List.of(new Destination(
                Map.of(Language.FRENCH, "Sud", Language.ENGLISH, "South"), new Place("islands", 1.5, 80, -3, 0, 0), 500,
                Material.PAPER, 200, List.of(48, 49)))), settings);
        assertEquals(Set.of("islands"), settings.worlds());
    }

    @Test
    void theShippedFileHasFourDestinationsAtTheSamePrice()
    {
        HeliportSettings settings = HeliportSettings.load(m_folder, getClass().getClassLoader());

        assertEquals(List.of(500, 500, 500, 500), settings.destinations().stream().map(Destination::price).toList());
        assertEquals(15, settings.seconds());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            travel-seconds: 15 | travel-seconds: -1 | travel-seconds
            price: 500         | ''                 | destinations.south.price
            price: 500         | price: -1          | destinations.south.price
            ', en: South'      | ''                 | destinations.south.name.en
            world: islands,    | ''                 | destinations.south.place.world
            item: PAPER        | item: HELICOPTER   | destinations.south.icon.item
            [48, 49]           | [48, 54]           | destinations.south.slots
            [48, 49]           | [48, 48]           | destinations.south.slots
            [48, 49]           | []                 | destinations.south.slots
            """)
    void refusesAMistakeAndNamesIt(String _right, String _wrong, String _expected)
    {
        Exception error = assertThrows(IllegalStateException.class, () -> load(VALID.replace(_right, _wrong)));

        assertTrue(error.getMessage().startsWith("heliport.yml: " + _expected), error.getMessage());
    }
}
