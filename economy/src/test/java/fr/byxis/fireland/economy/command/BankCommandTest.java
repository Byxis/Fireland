package fr.byxis.fireland.economy.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.bank.Bank;
import fr.byxis.fireland.economy.bank.BankAccount;
import fr.byxis.fireland.economy.bank.BankAccountRepository;
import fr.byxis.fireland.economy.bank.BankChests;
import fr.byxis.fireland.economy.bank.BankInspection;
import fr.byxis.fireland.economy.bank.BankItemRepository;
import fr.byxis.fireland.economy.bank.BankItems;
import fr.byxis.fireland.economy.bank.BankMenu;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BankCommandTest
{
    private static final int MONEY = 10;
    private static final int UPGRADE = 11;
    private static final int CHEST = 13;
    private static final int NEXT = 50;

    private EconomyServer m_server;
    private PlayerMock m_player;
    private PlayerMock m_admin;
    private CommandSender m_console;
    private Bank m_bank;
    private BankItems m_items;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_player = m_server.join("Anna");
        m_admin = m_server.join("Ben");
        m_console = m_server.get().getConsoleSender();
        m_server.allow(m_admin, EconomyPermission.BANK_SEE, EconomyPermission.BANK_SET);
        m_bank = new Bank(m_server.accounts(), m_server.wallet());
        m_items = new BankItems(new BankItemRepository(m_server.database().get()), m_server.background(),
                EconomyServer.logger());
        BankMenu menu = new BankMenu(m_bank, new BankChests(m_bank, m_items, m_server.messages()), m_server.messages());
        m_server.register(new BankCommand(m_server.commandSupport(), m_bank, menu,
                new BankInspection(m_server.accounts(), new BankAccountRepository(m_server.database().get()), m_items,
                        m_server.background(), m_server.messages()), EconomyServer.logger()));
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    @Test
    void opensTheBankOfThePlayerWhoTalksToABanker() throws CommandSyntaxException
    {
        assertThrows(CommandSyntaxException.class, () -> m_server.run(m_player, "bank"));
        assertEquals(List.of("command.not-connected"), m_server.run(m_console, "bank open Nobody"));

        m_server.run(m_console, "bank open Anna");
        assertTrue(EconomyServer.hasMenu(m_player));
        assertEquals(List.of("bank.money.name", "bank.money.deposit", "bank.money.withdraw", "bank.money.all"),
                EconomyServer.icon(m_player, MONEY));
    }

    @Test
    void opensTheirOwnBankOnlyWithThePermission() throws CommandSyntaxException
    {
        m_server.run(m_admin, "bank");
        assertFalse(EconomyServer.hasMenu(m_admin));
        m_server.allow(m_admin, EconomyPermission.BANK_OPEN);
        m_server.run(m_admin, "bank");
        assertTrue(EconomyServer.hasMenu(m_admin));
        assertEquals(List.of("command.players-only"), m_server.run(m_console, "bank"));
    }

    @Test
    void theResourcePackHasTheDrawings() throws CommandSyntaxException
    {
        m_server.run(m_console, "bank open Anna");
        assertEquals(Set.of(), ResourcePack.missingFor(m_player));

        m_server.run(m_admin, "bank set upgrade Anna 6");
        m_server.run(m_console, "bank open Anna");
        assertEquals(Set.of(), ResourcePack.missingFor(m_player));

        m_server.run(m_admin, "bank see Anna");
        assertEquals(Set.of(), ResourcePack.missingFor(m_admin));
    }

    @Test
    void movesTheMoneyWithTheMenu() throws CommandSyntaxException
    {
        m_server.wallet().set(m_player, "1250");
        m_server.run(m_console, "bank open Anna");
        EconomyServer.click(m_player, MONEY, ClickType.LEFT);
        assertEquals(100, m_bank.account(m_player).money());
        EconomyServer.click(m_player, MONEY, ClickType.SHIFT_LEFT);
        assertEquals(1000, m_bank.account(m_player).money());
        EconomyServer.click(m_player, MONEY, ClickType.LEFT);
        assertEquals(List.of("bank.money.no-deposit"), EconomyServer.read(m_player));
        EconomyServer.click(m_player, MONEY, ClickType.RIGHT);
        assertEquals(900, m_bank.account(m_player).money());
        EconomyServer.click(m_player, UPGRADE, ClickType.LEFT);
        assertEquals(List.of("bank.upgrade.too-expensive"), EconomyServer.read(m_player));
        EconomyServer.click(m_player, MONEY, ClickType.SHIFT_RIGHT);
        EconomyServer.click(m_player, UPGRADE, ClickType.LEFT);
        assertEquals(List.of("bank.upgrade.done"), EconomyServer.read(m_player));
        assertEquals(new BankAccount(0, 1), m_bank.account(m_player));
        EconomyServer.click(m_player, MONEY, ClickType.RIGHT);
        assertEquals(List.of("bank.money.no-withdrawal"), EconomyServer.read(m_player));
    }

    @Test
    void changesABankForTheStaff() throws CommandSyntaxException
    {
        assertEquals(List.of("bank.changed"), m_server.run(m_admin, "bank set money Anna 500"));
        assertEquals(List.of("bank.changed"), m_server.run(m_admin, "bank set upgrade Anna 6"));
        assertEquals(new BankAccount(500, 6), m_bank.account(m_player));
        assertThrows(CommandSyntaxException.class, () -> m_server.run(m_admin, "bank set upgrade Anna 7"));
        assertThrows(CommandSyntaxException.class, () -> m_server.run(m_admin, "bank set money Anna -1"));
        m_server.run(m_console, "bank open Anna");
        assertEquals(List.of("bank.upgrade.maximum"), EconomyServer.icon(m_player, UPGRADE));
    }

    @Test
    void showsABankWithoutLettingTheStaffTouchIt() throws CommandSyntaxException
    {
        m_items.save(m_player.getUniqueId(), 0, Map.of(0, ItemStack.of(Material.DIAMOND)));
        m_items.save(m_player.getUniqueId(), 1, Map.of(60, ItemStack.of(Material.DIRT)));
        m_server.run(m_admin, "bank see Anna");
        assertEquals(Material.DIAMOND, m_admin.getOpenInventory().getTopInventory().getItem(0).getType());
        EconomyServer.click(m_admin, 0, ClickType.LEFT);
        assertEquals(Material.DIAMOND, m_admin.getOpenInventory().getTopInventory().getItem(0).getType());
        assertTrue(m_admin.getItemOnCursor().isEmpty());

        EconomyServer.click(m_admin, NEXT, ClickType.LEFT);
        assertEquals(Material.DIRT, m_admin.getOpenInventory().getTopInventory().getItem(15).getType());
        assertEquals(List.of("command.unknown-player"), m_server.run(m_admin, "bank see Nobody"));
    }

    @Test
    void showsTheBankOfADisconnectedPlayer() throws CommandSyntaxException
    {
        new BankAccountRepository(m_server.database().get()).save(m_player.getUniqueId(), new BankAccount(7, 2));
        m_player.disconnect();
        m_server.run(m_admin, "bank see Anna");
        assertTrue(EconomyServer.hasMenu(m_admin));
    }

    @Test
    void opensAChestFromTheMenu() throws CommandSyntaxException
    {
        m_server.run(m_console, "bank open Anna");
        EconomyServer.click(m_player, CHEST, ClickType.LEFT);
        assertFalse(EconomyServer.hasMenu(m_player));
        assertEquals(9, m_player.getOpenInventory().getTopInventory().getSize());
    }
}
