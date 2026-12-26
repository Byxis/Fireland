package fr.byxis.fireland.faction.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.faction.FactionPermission;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ZoneCommandTest
{
    @TempDir
    private Path m_folder;

    private ZoneServer m_server;
    private PlayerMock m_staff;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new ZoneServer(m_folder);
        m_staff = m_server.join("Anna");
        m_server.economy().allow(m_staff, FactionPermission.ZONE);
        m_server.economy().register(m_server.command());
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void theStaffPlacesAZoneWhereItStands() throws CommandSyntaxException
    {
        assertEquals(List.of("zone.staff.created"), run("zone create old-mine 8"));
        Zone mine = m_server.file().find("old-mine").orElseThrow();
        assertEquals(8, mine.value(ZoneValue.RADIUS));
        assertEquals(BlockPlace.of(m_staff.getLocation()), mine.center());
        assertEquals(List.of("zone.staff.exists"), run("zone create old-mine 8"));
        assertEquals(List.of("zone.staff.name-invalid"), run("zone create Mine 8"));
    }

    @Test
    void theStaffChangesTheValues() throws CommandSyntaxException
    {
        assertEquals(List.of("zone.staff.changed"), run("zone set harbor daily-money 900"));
        assertEquals(900, m_server.harbor().value(ZoneValue.DAILY_MONEY));
        assertEquals(List.of("zone.staff.unknown-value"), run("zone set harbor size 900"));
        assertEquals(List.of("zone.staff.too-small"), run("zone set harbor radius 0"));
        assertEquals(List.of("zone.staff.unknown"), run("zone set port daily-money 900"));
        assertEquals(List.of("zone.staff.arrival"), run("zone set harbor teleport"));
        assertEquals(Optional.of(BlockPlace.of(m_staff.getLocation())), m_server.harbor().arrival());
    }

    @Test
    void aDeletedZoneHasNoOwner() throws CommandSyntaxException
    {
        m_server.own(m_server.lead("Ben", "Ours"));
        assertEquals(List.of("zone.staff.deleted"), run("zone delete harbor"));
        assertEquals(Optional.empty(), m_server.file().find(ZoneServer.HARBOR));
        assertEquals(Optional.empty(), m_server.zones().ownerOf(ZoneServer.HARBOR));
    }

    private List<String> run(String _command) throws CommandSyntaxException
    {
        return m_server.economy().run(m_staff, _command);
    }
}
