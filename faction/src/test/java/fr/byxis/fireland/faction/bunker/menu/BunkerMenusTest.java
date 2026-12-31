package fr.byxis.fireland.faction.bunker.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.faction.bunker.BunkerPermission;
import fr.byxis.fireland.faction.bunker.BunkerServer;
import fr.byxis.fireland.faction.bunker.listener.BunkerBlocks;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BunkerMenusTest
{
    private static final int LEAVE = 10;
    private static final int UPGRADE = 12;
    private static final int SKINS = 14;
    private static final int INVITE = 16;
    private static final int KITCHEN = 13;
    private static final int SHOP_INFO = 49;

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
        BunkerServer.Services services = m_server.services();
        SkinMenu skins = new SkinMenu(services.bunkers(), m_server.rules(), services.sites(), services.skins(),
                services.visits(), services.actions(), m_server.economy().messages());
        BunkerBlocks blocks = new BunkerBlocks(services.visits(),
                new BunkerMenu(m_server.factions().factions(), services.bunkers(), m_server.rules(), services.visits(),
                        services.actions(), services.machines(), skins, m_server.factions().texts()),
                new MachineMenu(m_server.rules(), services.machines(), services.visits(),
                        services.actions(), m_server.items(), m_server.economy().messages()),
                new ChestMenu(m_server.rules(), services.visits(), services.actions(),
                        m_server.economy().messages()));
        m_server.economy().get().getPluginManager().registerEvents(blocks, m_server.economy().plugin());
        EconomyServer.read(m_leader);
        EconomyServer.read(m_member);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    private PlayerInteractEvent click(PlayerMock _player, Material _block, EquipmentSlot _hand)
    {
        Block block = new Location(_player.getWorld(), 3, 64, 3).getBlock();
        block.setType(_block);
        PlayerInteractEvent event = new PlayerInteractEvent(_player, Action.RIGHT_CLICK_BLOCK, null, block,
                BlockFace.NORTH, _hand);
        m_server.economy().get().getPluginManager().callEvent(event);
        return event;
    }

    private void click(PlayerMock _player, Material _block)
    {
        assertEquals(Event.Result.DENY, click(_player, _block, EquipmentSlot.HAND).useInteractedBlock());
    }

    @Test
    void theLeaderUpgradesFromThePanel()
    {
        click(m_leader, Material.DEAD_HORN_CORAL_WALL_FAN);

        assertEquals(List.of("bunker.upgrade.next", "bunker.upgrade.faction", "bunker.upgrade.money",
                "bunker.upgrade.product"), EconomyServer.icon(m_leader, UPGRADE));
        EconomyServer.click(m_leader, UPGRADE, ClickType.LEFT);
        m_server.factions().accept();
        assertEquals(2, m_server.bunkerOf(m_leader).level());
    }

    @Test
    void aRefusedUpgradeComesBackToThePanel()
    {
        click(m_leader, Material.DEAD_HORN_CORAL_WALL_FAN);
        EconomyServer.click(m_leader, UPGRADE, ClickType.LEFT);

        m_server.factions().refuse();

        assertEquals("bunker.upgrade.next", EconomyServer.icon(m_leader, UPGRADE).getFirst());
        assertEquals(1, m_server.bunkerOf(m_leader).level());
    }

    @Test
    void aMemberReadsWithoutUpgrading()
    {
        click(m_member, Material.DEAD_HORN_CORAL_WALL_FAN);

        assertEquals("bunker.menu.leader", EconomyServer.icon(m_member, UPGRADE).getLast());
        assertEquals(List.of("bunker.menu.invite", "bunker.menu.moderator"), EconomyServer.icon(m_member, INVITE));
        EconomyServer.click(m_member, UPGRADE, ClickType.LEFT);
        assertFalse(m_server.factions().isAsking());
        EconomyServer.click(m_member, LEAVE, ClickType.LEFT);
        assertFalse(m_server.isInBunkerWorld(m_member));
    }

    @Test
    void eachUpgradeSaysWhatItBrings()
    {
        m_server.setLevel(m_leader, 7);
        click(m_leader, Material.DEAD_HORN_CORAL_WALL_FAN);
        assertEquals(List.of("bunker.upgrade.next", "bunker.upgrade.faction", "bunker.upgrade.money",
                "bunker.upgrade.tokens", "bunker.upgrade.chests"), EconomyServer.icon(m_leader, UPGRADE));
        m_server.setLevel(m_leader, 12);
        click(m_leader, Material.DEAD_HORN_CORAL_WALL_FAN);
        assertEquals("bunker.upgrade.look", EconomyServer.icon(m_leader, UPGRADE).getLast());
        m_server.setLevel(m_leader, 13);
        click(m_leader, Material.DEAD_HORN_CORAL_WALL_FAN);
        assertEquals(List.of("bunker.upgrade.last"), EconomyServer.icon(m_leader, UPGRADE));
    }

    @Test
    void theLooksShowOnlyTheOwnedOnesAndWhereToBuyTheOthers()
    {
        click(m_leader, Material.DEAD_HORN_CORAL_WALL_FAN);
        EconomyServer.click(m_leader, SKINS, ClickType.LEFT);

        assertEquals(Set.of(), ResourcePack.missingFor(m_leader));
        assertEquals(List.of("bunker.skins.name", "bunker.skins.equipped"), EconomyServer.icon(m_leader, 0));
        assertNull(m_leader.getOpenInventory().getTopInventory().getItem(1));
        assertEquals(List.of("bunker.skins.shop", "bunker.skins.shop-about"), EconomyServer.icon(m_leader, SHOP_INFO));
    }

    @Test
    void theOwnedLooksSayWhyTheyAreRefused()
    {
        m_server.hideSkin("tropical");
        m_leader.addAttachment(m_server.economy().plugin(), "fireland.bunker.skin.tropical", true);
        m_leader.addAttachment(m_server.economy().plugin(), "fireland.bunker.skin.aquatique", true);
        click(m_leader, Material.DEAD_HORN_CORAL_WALL_FAN);
        EconomyServer.click(m_leader, SKINS, ClickType.LEFT);

        assertEquals(List.of("bunker.skins.name", "bunker.skins.missing"), EconomyServer.icon(m_leader, 1));
        EconomyServer.click(m_leader, 2, ClickType.LEFT);
        assertEquals("aquatique", m_server.bunkerOf(m_leader).skin());
        click(m_leader, Material.DEAD_HORN_CORAL_WALL_FAN);
        EconomyServer.click(m_leader, SKINS, ClickType.LEFT);
        assertEquals(List.of("bunker.skins.name", "bunker.skins.wait"), EconomyServer.icon(m_leader, 0));
    }

    @Test
    void theInvitationsHavePages()
    {
        for (int number = 100; number < 150; number++)
        {
            m_server.join("Player" + number);
        }
        click(m_leader, Material.DEAD_HORN_CORAL_WALL_FAN);
        EconomyServer.click(m_leader, INVITE, ClickType.LEFT);
        assertEquals(Set.of(), ResourcePack.missingFor(m_leader));
        assertEquals(45, EconomyServer.countIcons(m_leader, "bunker.invite.player"));
        EconomyServer.click(m_leader, 50, ClickType.LEFT);
        assertEquals(5, EconomyServer.countIcons(m_leader, "bunker.invite.player"));

        EconomyServer.click(m_leader, 0, ClickType.LEFT);
        assertEquals(List.of("bunker.invitation.sent"), EconomyServer.read(m_leader));
        EconomyServer.click(m_leader, 48, ClickType.LEFT);
        assertEquals(45, EconomyServer.countIcons(m_leader, "bunker.invite.player"));
    }

    @Test
    void aHiddenPlayerCannotBeInvited()
    {
        m_server.join("Carl");
        m_leader.hidePlayer(MockBukkit.createMockPlugin(), m_server.join("Dora"));
        click(m_leader, Material.DEAD_HORN_CORAL_WALL_FAN);
        EconomyServer.click(m_leader, INVITE, ClickType.LEFT);

        assertEquals(1, EconomyServer.countIcons(m_leader, "bunker.invite.player"));
    }

    @Test
    void aMachineGivesWhatItMadeOnce()
    {
        m_server.setLevel(m_leader, 2);
        m_server.wait(Duration.ofDays(3));
        click(m_member, Material.SMOKER);
        click(m_leader, Material.SMOKER);
        EconomyServer.click(m_member, KITCHEN, ClickType.LEFT);
        EconomyServer.click(m_leader, KITCHEN, ClickType.LEFT);

        assertEquals(32, countSteaks(m_member));
        assertEquals(0, countSteaks(m_leader));
        assertEquals(List.of("bunker.taken"), EconomyServer.read(m_member));
        assertEquals(List.of("bunker.refused.machine-empty"), EconomyServer.read(m_leader));
    }

    @Test
    void whatDoesNotFitStaysInTheMachine()
    {
        m_server.setLevel(m_leader, 3);
        m_server.wait(Duration.ofDays(1));
        for (int slot = 0; slot < m_member.getInventory().getSize(); slot++)
        {
            m_member.getInventory().setItem(slot, ItemStack.of(Material.DIRT, 64));
        }
        click(m_member, Material.SMOKER);
        EconomyServer.click(m_member, KITCHEN, ClickType.LEFT);
        assertEquals(List.of("bunker.refused.inventory-full"), EconomyServer.read(m_member));

        ItemStack steaks = m_server.items().create("steak", 54).orElseThrow();
        m_member.getInventory().setItem(5, steaks);
        EconomyServer.click(m_member, KITCHEN, ClickType.LEFT);
        assertEquals(54, m_server.services().machines().count(m_server.bunkerOf(m_leader),
                m_server.rules().products().getFirst()));
    }

    @Test
    void anItemWhosePluginIsMissingStaysInTheMachine()
    {
        m_server.setLevel(m_leader, 5);
        m_server.wait(Duration.ofDays(1));
        m_server.removeItems();
        click(m_member, Material.SMITHING_TABLE);
        EconomyServer.click(m_member, 11, ClickType.LEFT);

        assertEquals(List.of("bunker.refused.item-unavailable"), EconomyServer.read(m_member));
        assertEquals(32, m_server.services().machines().count(m_server.bunkerOf(m_leader),
                m_server.rules().products().get(1)));
    }

    @Test
    void aMachineOfAnotherLevelIsLocked()
    {
        click(m_member, Material.BREWING_STAND);

        assertEquals("bunker.machine.locked", EconomyServer.icon(m_member, 11).getLast());
    }

    @ParameterizedTest
    @EnumSource(names = {"DEAD_HORN_CORAL_WALL_FAN", "CHEST", "SMOKER", "BREWING_STAND"})
    void theResourcePackHasTheDrawings(Material _block)
    {
        click(m_leader, _block);

        assertEquals(Set.of(), ResourcePack.missingFor(m_leader));
    }

    @Test
    void theClosedChestsAreShown()
    {
        click(m_member, Material.CHEST);

        assertEquals(1, EconomyServer.countIcons(m_member, "bunker.chests.open")
                - countLocked(m_member));
        EconomyServer.click(m_member, 2, ClickType.LEFT);
        assertEquals(54, m_member.getOpenInventory().getTopInventory().getSize());
    }

    @Test
    void aVisitorOnlyLeaves()
    {
        PlayerMock visitor = m_server.join("Carl");
        m_server.services().visits().invite(m_leader, visitor);
        m_server.services().visits().join(visitor, m_server.factions().factionOf(m_leader));
        EconomyServer.read(visitor);

        click(visitor, Material.SMOKER);
        click(visitor, Material.CHEST);
        assertEquals(List.of("bunker.refused.visitor", "bunker.refused.visitor"), EconomyServer.read(visitor));
        click(visitor, Material.DEAD_HORN_CORAL_WALL_FAN);
        EconomyServer.click(visitor, LEAVE, ClickType.LEFT);
        assertFalse(m_server.isInBunkerWorld(visitor));
    }

    @Test
    void theStaffUsesEverything()
    {
        PlayerMock staff = m_server.join("Carl");
        m_server.economy().allow(staff, BunkerPermission.MANAGE);
        m_server.services().visits().join(staff, m_server.factions().factionOf(m_leader));
        m_server.setLevel(m_leader, 2);
        m_server.wait(Duration.ofDays(1));

        click(staff, Material.SMOKER);
        EconomyServer.click(staff, KITCHEN, ClickType.LEFT);
        assertEquals(32, countSteaks(staff));
        click(staff, Material.CHEST);
        EconomyServer.click(staff, 2, ClickType.LEFT);
        assertEquals(54, staff.getOpenInventory().getTopInventory().getSize());
    }

    @Test
    void theOtherBlocksAndTheOtherHandOpenNothing()
    {
        assertEquals(Event.Result.ALLOW,
                click(m_member, Material.STONE, EquipmentSlot.HAND).useInteractedBlock());
        click(m_member, Material.CHEST, EquipmentSlot.OFF_HAND);
        assertFalse(EconomyServer.hasMenu(m_member));
        m_server.services().visits().leave(m_member);
        assertEquals(Event.Result.ALLOW,
                click(m_member, Material.CHEST, EquipmentSlot.HAND).useInteractedBlock());
    }

    private static int countSteaks(PlayerMock _player)
    {
        return _player.getInventory().all(Material.COOKED_BEEF).values().stream().mapToInt(ItemStack::getAmount).sum();
    }

    private static long countLocked(PlayerMock _player)
    {
        return IntStream.range(0, 27)
                .filter(slot -> EconomyServer.icon(_player, slot).contains("bunker.chests.locked")).count();
    }
}
