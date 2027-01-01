package fr.byxis.fireland.world.envoy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.place.BlockPlace;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EnvoyPlacesTest
{
    private static final BlockPlace NEAR = new BlockPlace("world", 10, 64, -5);
    private static final BlockPlace FAR = new BlockPlace("world", 900, 70, 900);

    @TempDir
    private Path m_folder;

    @Test
    void keepsThePlacesInItsFile()
    {
        EnvoyPlaces places = EnvoyPlaces.load(m_folder);

        assertTrue(places.add(NEAR));
        assertTrue(places.add(FAR));
        assertFalse(places.add(NEAR));

        assertEquals(List.of(NEAR, FAR), EnvoyPlaces.load(m_folder).all());
    }

    @Test
    void removesTheNearestPlaceOfTheWorld()
    {
        EnvoyPlaces places = EnvoyPlaces.load(m_folder);
        places.add(FAR);
        places.add(NEAR);

        assertEquals(Optional.of(NEAR), places.removeNearest(new BlockPlace("world", 0, 64, 0)));
        assertEquals(Optional.empty(), places.removeNearest(new BlockPlace("nether", 0, 64, 0)));
        assertEquals(List.of(FAR), EnvoyPlaces.load(m_folder).all());
    }

    @Test
    void refusesAWrongLine() throws IOException
    {
        Files.writeString(m_folder.resolve(EnvoyPlaces.FILE), "places: ['world 1 two 3']");

        assertThrows(IllegalStateException.class, () -> EnvoyPlaces.load(m_folder));
    }
}
