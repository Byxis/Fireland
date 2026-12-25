package fr.byxis.fireland.faction.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.faction.Perk;
import fr.byxis.fireland.faction.menu.FactionMenu;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ZoneMenuTest
{
    private static final int PREVIOUS = 48;
    private static final int NEXT = 50;

    @TempDir
    private Path m_folder;

    private ZoneServer m_server;
    private PlayerMock m_wolf;
    private ZoneMenu m_menu;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new ZoneServer(m_folder);
        m_wolf = m_server.lead("Anna", "Loups");
        ZoneTravel travel = new ZoneTravel(m_server.file(), m_server.zones(), m_server.factions().factions(),
                m_server.economy().wallet(), new Travels(m_server.economy().plugin(), m_server.messages()),
                player -> true, m_server.messages(), m_server.factions().clock());
        m_menu = new ZoneMenu(m_server.file(), m_server.zones(), m_server.factions().factions(), travel,
                m_server.messages(), m_server.factions().clock());
        m_server.file().create("airport", BlockPlace.of(m_server.center().add(500, 0, 0)), 5);
        m_server.own(m_wolf);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void theZonesOfTheFactionComeFirst()
    {
        open();
        assertEquals(Set.of(), ResourcePack.missingFor(m_wolf));
        assertEquals(List.of("zone.menu.name", "zone.menu.owner", "zone.menu.contestable", "zone.menu.end",
                "zone.menu.daily", "zone.menu.held"), EconomyServer.icon(m_wolf, 10));
        assertEquals(List.of("zone.menu.name", "zone.menu.free", "zone.menu.daily", "zone.menu.held"),
                EconomyServer.icon(m_wolf, 11));
    }

    @Test
    void aClickStartsTheTeleportOnceThePerkIsBought()
    {
        m_server.factions().set(m_wolf, 1, 0, Perk.ZONE_TELEPORT);
        open();
        assertEquals(Set.of(), ResourcePack.missingFor(m_wolf));
        assertEquals("zone.menu.travel", EconomyServer.icon(m_wolf, 10).getLast());
        EconomyServer.read(m_wolf);
        EconomyServer.click(m_wolf, 10, ClickType.LEFT);
        assertFalse(EconomyServer.hasMenu(m_wolf));
        assertEquals(List.of("zone.travel.no-arrival"), EconomyServer.read(m_wolf));
    }

    @Test
    void theZonesHavePages()
    {
        for (int number = 0; number < 15; number++)
        {
            m_server.file().create("outpost-" + number, BlockPlace.of(m_server.center().add(500, 0, 0)), 5);
        }
        open();
        assertEquals(15, EconomyServer.countIcons(m_wolf, "zone.menu.name"));
        assertEquals(Set.of(), ResourcePack.missingFor(m_wolf));

        EconomyServer.click(m_wolf, NEXT, ClickType.LEFT);
        assertEquals(2, EconomyServer.countIcons(m_wolf, "zone.menu.name"));

        EconomyServer.click(m_wolf, PREVIOUS, ClickType.LEFT);
        assertEquals(15, EconomyServer.countIcons(m_wolf, "zone.menu.name"));
    }

    private void open()
    {
        FactionMenu faction = new FactionMenu(m_server.factions().factions(), m_server.factions().rules(),
                m_server.factions().actions(), m_server.factions().texts());
        faction.addButton(32, new MenuCard(21, 3, 2), (player, owner) -> m_menu.button(player, click -> faction.open(click.player())));
        faction.open(m_wolf);
        assertEquals(List.of("zone.menu.button", "zone.menu.about"), EconomyServer.icon(m_wolf, 32));
        EconomyServer.click(m_wolf, 32, ClickType.LEFT);
    }
}
