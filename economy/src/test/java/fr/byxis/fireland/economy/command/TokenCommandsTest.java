package fr.byxis.fireland.economy.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.InvoiceMenu;
import java.sql.SQLException;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class TokenCommandsTest
{
    private static final int PREVIOUS = 48;
    private static final int BALANCE = 49;
    private static final int NEXT = 50;

    private EconomyServer m_server;
    private PlayerMock m_player;
    private PlayerMock m_admin;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_player = m_server.join("Anna");
        m_admin = m_server.join("Ben");
        m_server.allow(m_player, EconomyPermission.TOKENS_VIEW, EconomyPermission.INVOICES_VIEW);
        m_server.allow(m_admin, EconomyPermission.TOKENS_MANAGE, EconomyPermission.INVOICES_OTHERS);
        CommandSupport support = m_server.commandSupport();
        m_server.register(new TokensCommand(support, m_server.tokens()));
        m_server.register(new InvoicesCommand(support,
                new InvoiceMenu(m_server.tokens(), m_server.players(), m_server.messages(), ZoneOffset.UTC)));
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private int balance()
    {
        return m_server.tokens().balance(m_player.getUniqueId()).orElseThrow();
    }

    @Test
    void separatesThePlayersFromTheStaff() throws CommandSyntaxException
    {
        assertEquals(List.of("tokens.balance"), m_server.run(m_player, "tokens"));
        assertThrows(CommandSyntaxException.class, () -> m_server.run(m_player, "tokens give Anna 5"));
        assertThrows(CommandSyntaxException.class, () -> m_server.run(m_player, "invoices Ben"));
        assertEquals(List.of("command.players-only"), m_server.run(m_server.get().getConsoleSender(), "invoices"));
    }

    @Test
    void changesTheTokensOfAPlayer() throws CommandSyntaxException
    {
        assertEquals(List.of("tokens.changed"), m_server.run(m_admin, "tokens give anna 5"));
        assertEquals(List.of("tokens.changed"), m_server.run(m_server.get().getConsoleSender(), "tokens take Anna 3"));
        assertEquals(2, balance());
        assertEquals(List.of("tokens.changed"), m_server.run(m_admin, "tokens set Anna 40"));
        assertEquals(List.of("tokens.unchanged"), m_server.run(m_admin, "tokens set Anna 40"));
        assertEquals(40, balance());
        assertEquals(List.of("command.unknown-player"), m_server.run(m_admin, "tokens give Nobody 5"));
        assertThrows(CommandSyntaxException.class, () -> m_server.run(m_admin, "tokens give Anna 0"));
    }

    @Test
    void asksForAConfirmationBeforeANegativeBalance() throws CommandSyntaxException
    {
        assertEquals(List.of("tokens.confirm"), m_server.run(m_admin, "tokens take Anna 5"));
        assertEquals(List.of("tokens.confirm"), m_server.run(m_admin, "tokens set Anna -1"));
        assertEquals(0, balance());

        assertEquals(List.of("tokens.changed"), m_server.run(m_admin, "tokens take Anna 5 confirm"));
        assertEquals(-5, balance());
        assertEquals(List.of("tokens.changed"), m_server.run(m_admin, "tokens set Anna -1 confirm"));
        assertEquals(-1, balance());
    }

    @Test
    void showsTheInvoicesOfTheSender() throws CommandSyntaxException
    {
        m_server.run(m_player, "invoices");
        assertEquals(1, EconomyServer.countIcons(m_player, "invoices.empty"));

        m_server.run(m_admin, "tokens give Anna 5");
        m_server.tokens().give(m_player.getUniqueId(), 5, Reason.QUEST, "Daily");
        m_server.run(m_player, "invoices");
        assertEquals(List.of("invoices.number", "invoices.given", "invoices.reason", "invoices.detail",
                "invoices.balance-after", "invoices.date", "invoices.pending"), EconomyServer.icon(m_player, 0));
        assertEquals(List.of("invoices.number", "invoices.given", "invoices.reason", "invoices.balance-after",
                "invoices.author", "invoices.date"), EconomyServer.icon(m_player, 1));
        assertEquals(Set.of(), ResourcePack.missingFor(m_player));
        assertEquals(List.of("invoices.balance"), EconomyServer.icon(m_player, BALANCE));
    }

    @Test
    void turnsThePagesOfADisconnectedPlayer() throws CommandSyntaxException
    {
        for (int i = 0; i < 50; i++)
        {
            m_server.tokens().give(m_player.getUniqueId(), 1, Reason.QUEST, "");
        }
        m_player.disconnect();

        m_server.run(m_admin, "invoices Anna");
        assertEquals(45, EconomyServer.countIcons(m_admin, "invoices.number"));
        assertEquals(List.of("economy.next-page"), EconomyServer.icon(m_admin, NEXT));

        EconomyServer.click(m_admin, NEXT, ClickType.LEFT);
        assertEquals(5, EconomyServer.countIcons(m_admin, "invoices.number"));
        assertFalse(EconomyServer.icon(m_admin, NEXT).contains("economy.next-page"));

        EconomyServer.click(m_admin, PREVIOUS, ClickType.LEFT);
        assertEquals(45, EconomyServer.countIcons(m_admin, "invoices.number"));
        assertTrue(EconomyServer.hasMenu(m_admin));
    }

    @Test
    void tellsWhenTheDatabaseDoesNotAnswer() throws CommandSyntaxException, SQLException
    {
        m_server.database().hide("economy_invoices");
        assertEquals(List.of("economy.unavailable"), m_server.run(m_player, "invoices"));
        assertEquals(List.of("economy.unavailable"), m_server.run(m_admin, "tokens give Anna 5"));
        assertFalse(EconomyServer.hasMenu(m_player));
    }

    @Test
    void showsWhichInvoicesAreNotFinal() throws CommandSyntaxException
    {
        m_server.tokens().give(m_player.getUniqueId(), 5, Reason.QUEST, "");
        m_server.run(m_player, "invoices");
        assertEquals("invoices.pending", EconomyServer.icon(m_player, 0).getLast());

        m_server.tokens().cancelPending();
        m_server.run(m_player, "invoices");
        assertEquals(Set.of(), ResourcePack.missingFor(m_player));
        assertEquals("invoices.cancelled", EconomyServer.icon(m_player, 0).getLast());
    }
}
