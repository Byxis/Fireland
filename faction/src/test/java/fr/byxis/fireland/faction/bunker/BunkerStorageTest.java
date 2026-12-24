package fr.byxis.fireland.faction.bunker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import fr.byxis.fireland.economy.EconomyServer;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BunkerStorageTest
{
    @TempDir
    private Path m_folder;

    private BunkerServer m_server;
    private PlayerMock m_leader;
    private PlayerMock m_member;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new BunkerServer(m_folder);
        m_leader = m_server.join("Anna");
        m_member = m_server.join("Ben");
        m_server.settle(m_leader, "Loups", m_member);
        m_server.services().visits().enter(m_member);
        EconomyServer.read(m_leader);
        EconomyServer.read(m_member);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    private Inventory open(PlayerMock _player, int _chest)
    {
        m_server.services().actions().openChest(_player, _chest);
        return _player.getOpenInventory().getTopInventory();
    }

    private void save()
    {
        m_server.economy().get().getPluginManager().callEvent(new PlayerDataSaveEvent(m_member.getUniqueId()));
    }

    private void restart()
    {
        m_leader.closeInventory();
        m_member.closeInventory();
        m_server.restart();
        m_server.services().visits().reconnect(m_leader);
        m_server.services().visits().reconnect(m_member);
        m_server.services().actions().enter(m_leader);
        EconomyServer.read(m_leader);
        m_server.services().visits().enter(m_member);
        EconomyServer.read(m_leader);
    }

    @Test
    void twoMembersUseTheSameChest()
    {
        assertSame(open(m_leader, 1), open(m_member, 1));
        assertEquals(54, open(m_leader, 1).getSize());
    }

    @Test
    void theItemsComeBackAfterAStart()
    {
        open(m_leader, 1).setItem(53, ItemStack.of(Material.DIAMOND, 7));
        save();
        restart();

        assertEquals(ItemStack.of(Material.DIAMOND, 7), open(m_leader, 1).getItem(53));
        open(m_leader, 1).clear();
        m_leader.closeInventory();
        save();
        restart();
        assertNull(open(m_leader, 1).getItem(53));
    }

    @Test
    void aChestThatStaysOpenIsSavedAgain()
    {
        Inventory chest = open(m_leader, 1);
        save();
        chest.setItem(0, ItemStack.of(Material.DIAMOND));
        save();
        restart();

        assertEquals(Material.DIAMOND, open(m_leader, 1).getItem(0).getType());
    }

    @Test
    void whatIsNotSavedIsUndoneTogether()
    {
        save();
        open(m_leader, 1).setItem(0, ItemStack.of(Material.DIAMOND));
        m_server.setLevel(m_leader, 5);
        restart();

        assertEquals(1, m_server.bunkerOf(m_leader).level());
        assertNull(open(m_leader, 1).getItem(0));
    }

    @Test
    void theChestsNeedALevelAndAMember()
    {
        open(m_leader, 2);
        assertEquals(List.of("bunker.refused.chest-locked"), EconomyServer.read(m_leader));
        PlayerMock visitor = m_server.join("Carl");
        m_server.services().visits().invite(m_leader, visitor);
        m_server.services().visits().join(visitor, m_server.factions().factionOf(m_leader));
        EconomyServer.read(visitor);
        open(visitor, 1);

        assertEquals(List.of("bunker.refused.visitor"), EconomyServer.read(visitor));
        m_server.economy().allow(visitor, BunkerPermission.MANAGE);
        assertEquals(54, open(visitor, 1).getSize());
    }

    @Test
    void anUnreadableChestKeepsItsItems()
    {
        save();
        write("INSERT INTO faction_bunker_items (faction, chest, slot, item) VALUES (1, 1, 0, 'broken')");
        restart();

        open(m_leader, 1);
        assertEquals(List.of("bunker.refused.chest-unreadable"), EconomyServer.read(m_leader));
        save();
        assertEquals(1, count("faction_bunker_items"));
    }

    @Test
    void theBunkerComesBackAfterAStart()
    {
        m_server.setLevel(m_leader, 3);
        m_server.wait(Duration.ofHours(6));
        m_server.services().bunkers()
                .put(m_server.bunkerOf(m_leader).withSkin("glace", m_server.services().bunkers().now()));
        Bunker before = m_server.bunkerOf(m_leader);
        save();
        restart();

        assertEquals(before, m_server.bunkerOf(m_leader));
    }

    @Test
    void theEndOfAFactionLeavesNothing()
    {
        open(m_leader, 1).setItem(0, ItemStack.of(Material.DIAMOND));
        save();
        assertEquals(1, count("faction_bunker_items"));
        m_server.factions().memberships().disband(m_leader);
        m_server.replay();
        save();

        for (String table : List.of("faction_bunkers", "faction_bunker_items", "faction_bunker_stocks", "faction_visits"))
        {
            assertEquals(0, count(table), table);
        }
    }

    @Test
    void aFailedSaveIsTriedAgain() throws SQLException
    {
        m_server.economy().database().hide("faction_bunkers");
        open(m_leader, 1).setItem(0, ItemStack.of(Material.DIAMOND));
        save();
        m_server.economy().database().show("faction_bunkers");
        assertEquals(0, count("faction_bunker_items"));

        save();
        assertEquals(1, count("faction_bunker_items"));
        assertEquals(1, count("faction_bunkers"));
    }

    private int count(String _table)
    {
        return Sql.inTransaction(m_server.economy().database().get(), "", connection -> Sql.query(connection,
                result -> result.getInt(1), "SELECT COUNT(*) FROM " + _table).getFirst());
    }

    private void write(String _sql)
    {
        Sql.inTransaction(m_server.economy().database().get(), "", connection -> Sql.update(connection, _sql));
    }
}
