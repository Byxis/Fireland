package fr.byxis.fireland.common.place;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class PlaceTest
{
    private World m_world;

    @BeforeEach
    void setUp()
    {
        m_world = MockBukkit.mock().addSimpleWorld("world");
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void comesBackToTheSamePlaceWithTheSameLook()
    {
        Location location = new Location(m_world, 1.25, 64, -3.5, 90, -10);

        assertEquals(Optional.of(location), Place.of(location).find());
    }

    @Test
    void aBlockGivesItsMiddle()
    {
        BlockPlace block = BlockPlace.of(new Location(m_world, -0.2, 64.9, 3.8));

        assertEquals(new BlockPlace("world", -1, 64, 3), block);
        assertEquals(Optional.of(new Location(m_world, -0.5, 64, 3.5)), block.location());
    }

    @Test
    void aMissingWorldHasNoLocation()
    {
        assertEquals(Optional.empty(), new Place("missing", 0, 64, 0, 0, 0).find());
        assertEquals(Optional.empty(), new BlockPlace("missing", 0, 64, 0).location());
    }
}
