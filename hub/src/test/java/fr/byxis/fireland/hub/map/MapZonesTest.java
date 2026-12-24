package fr.byxis.fireland.hub.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MapZonesTest
{
    private static final Area HARBOR = new Area(0, 0, 50, 50);
    private static final Area MARKET = new Area(51, 0, 80, 50);

    @TempDir
    private Path m_folder;
    private ZoneFiles m_files;
    private MapZones m_zones;

    @BeforeEach
    void setUp()
    {
        m_files = new ZoneFiles(m_folder);
        m_zones = new MapZones(m_files);
    }

    private MapZone reload(String _name)
    {
        return new MapZones(new ZoneFiles(m_folder)).find(_name).orElseThrow();
    }

    @Test
    void everyStepIsReadAgainAfterARestart()
    {
        MapZone zone = new MapZone("harbor", HARBOR);
        assertEquals(ZoneState.BUILDING, zone.state());
        for (MapZone step : List.of(zone, zone.submit("Anna"), zone.submit("Anna").refuse("Un toit: \"trop\" haut"),
                zone.submit("Ben").approve()))
        {
            m_zones.put(step);
            assertEquals(step, reload("harbor"));
        }
    }

    @Test
    void newLimitsAskForANewReview()
    {
        MapZone zone = new MapZone("harbor", HARBOR).submit("Anna").approve().resize(MARKET);

        assertEquals(new MapZone("harbor", MARKET), zone);
        assertFalse(zone.state().isReviewed());
        assertTrue(zone.submit("Anna").state().isReviewed());
        assertTrue(zone.submit("Anna").approve().state().isReviewed());
        assertFalse(zone.submit("Anna").refuse("No").state().isReviewed());
    }

    @Test
    void theZonesAreFoundByNameAndByPlace()
    {
        MapZone market = new MapZone("market", MARKET);
        MapZone harbor = new MapZone("harbor", HARBOR);
        m_zones.put(market);
        m_zones.put(harbor);

        assertEquals(List.of(harbor, market), List.copyOf(m_zones.all()));
        assertEquals(Optional.of(market), m_zones.at(51, 0));
        assertEquals(Optional.of(harbor), m_zones.at(50, 0));
        assertEquals(Optional.empty(), m_zones.at(81, 0));
        assertEquals(Optional.empty(), m_zones.find("tower"));
    }

    @Test
    void aZoneOnlyOverlapsItself()
    {
        MapZone harbor = new MapZone("harbor", HARBOR);
        m_zones.put(harbor);

        assertEquals(Optional.empty(), m_zones.findOverlap("market", MARKET));
        assertEquals(Optional.of(harbor), m_zones.findOverlap("market", MARKET.grow(1)));
        assertEquals(Optional.empty(), m_zones.findOverlap("harbor", HARBOR.grow(1)));
    }

    @Test
    void aNameThatIsNotAFileIsRefused()
    {
        for (String name : List.of("", "Harbor", "../harbor", "old harbor", "a".repeat(33)))
        {
            assertThrows(IllegalArgumentException.class, () -> new MapZone(name, HARBOR), name);
        }
        assertTrue(MapZone.isName("old-harbor_2"));
    }

    @Test
    void aMistakeInAFileIsTold() throws IOException
    {
        m_zones.put(new MapZone("harbor", HARBOR));
        Path file = m_folder.resolve("zones/harbor.yml");
        String content = Files.readString(file);

        for (String wrong : List.of(content.replace("BUILDING", "DONE"), content.replace("max-x: 50", "max-x: far"),
                content.replace("max-x: 50", "max-x: -50"), "{"))
        {
            Files.writeString(file, wrong);
            assertTrue(assertThrows(IllegalStateException.class, () -> new MapZones(m_files)).getMessage()
                    .contains("harbor.yml"));
        }
    }

    @Test
    void anApprovalThatFailsKeepsTheOlderOne() throws IOException
    {
        m_files.approve("harbor", Set.of(), file -> Files.writeString(file, "first"));

        assertThrows(UncheckedIOException.class, () -> m_files.approve("harbor", Set.of(), file ->
        {
            Files.writeString(file, "half");
            throw new IOException("The disk is full");
        }));

        assertEquals("first", Files.readString(m_files.approved("harbor")));
        m_files.removeApproved("harbor");
        assertFalse(Files.exists(m_files.approved("harbor")));
        m_files.removeApproved("harbor");
    }
}
