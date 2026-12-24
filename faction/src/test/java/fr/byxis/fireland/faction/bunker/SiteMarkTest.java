package fr.byxis.fireland.faction.bunker;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

class SiteMarkTest
{
    @TempDir
    private Path m_folder;
    private World m_world;
    private Path m_first;
    private Path m_second;

    @BeforeEach
    void start() throws IOException
    {
        m_world = MockBukkit.mock().addSimpleWorld("bunker");
        m_first = Files.writeString(m_folder.resolve("default1.schem"), "one");
        m_second = Files.writeString(m_folder.resolve("default2.schem"), "one");
    }

    @AfterEach
    void stop()
    {
        MockBukkit.unmock();
    }

    private Location corner(int _x)
    {
        return new Location(m_world, _x, 0, 0);
    }

    @Test
    void tellsWhatStandsAtEachPlace() throws IOException
    {
        assertFalse(SiteMark.isBuilt(corner(0), m_first));

        SiteMark.write(corner(0), m_first);

        assertTrue(SiteMark.isBuilt(corner(0), m_first));
        assertFalse(SiteMark.isBuilt(corner(0), m_second));
        assertFalse(SiteMark.isBuilt(corner(500), m_first));
    }

    @Test
    void aReplacedFileIsPastedAgain() throws IOException
    {
        SiteMark.write(corner(0), m_first);

        Files.writeString(m_first, "another look");

        assertFalse(SiteMark.isBuilt(corner(0), m_first));
    }

    @Test
    void forgetsAPlaceThatChanges() throws IOException
    {
        SiteMark.write(corner(0), m_first);

        SiteMark.remove(corner(0));

        assertFalse(SiteMark.isBuilt(corner(0), m_first));
    }
}
