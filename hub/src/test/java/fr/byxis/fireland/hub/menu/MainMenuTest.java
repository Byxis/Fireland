package fr.byxis.fireland.hub.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuListener;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.CommandRunner;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class MainMenuTest
{
    private static final int SLOT = 10;
    private static final int CARD_SLOT = 2;
    private static final int CLOSE_SLOT = 44;

    private final List<Player> m_clicks = new ArrayList<>();
    private ServerMock m_server;
    private Plugin m_plugin;
    private PlayerMock m_anna;
    private boolean m_mustChoose;
    private boolean m_hasPack;
    private Runnable m_later;
    private CommandRunner m_commands;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_plugin = MockBukkit.createMockPlugin();
        m_server.getPluginManager().registerEvents(new MenuListener(Runnable::run), m_plugin);
        m_anna = m_server.addPlayer("Anna");
        MainMenu menu = new MainMenu(TestMessages.create(),
                List.of(MenuEntry.of(SLOT, new MenuCard(CARD_SLOT, 2, 2), HubMessage.MENU_QUESTS, Material.BELL, m_clicks::add)),
                player -> m_hasPack, player -> new MenuFigures(BigDecimal.TEN, Optional.of(3), 12),
                name -> MenuIcon.of(Material.PAPER, name));
        m_commands = new CommandRunner(new HubCommand(new CommandSupport(TestMessages.create(), null), menu,
                (player, later) ->
                {
                    m_later = later;
                    return m_mustChoose;
                }));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void allow()
    {
        m_anna.addAttachment(m_plugin, HubPermission.HUB_OPEN.path(), true);
    }

    private boolean isMenuOpen()
    {
        Inventory opened = m_anna.getOpenInventory().getTopInventory();
        return opened != null && opened.getHolder() instanceof Menu;
    }

    @Test
    void aClickOpensWhatTheButtonShows() throws CommandSyntaxException
    {
        allow();
        m_commands.run(m_anna, "hub");

        assertTrue(isMenuOpen());
        assertEquals(Material.BELL, m_anna.getOpenInventory().getItem(SLOT).getType());
        m_anna.simulateInventoryClick(m_anna.getOpenInventory(), ClickType.LEFT, SLOT);

        assertEquals(List.of(m_anna), m_clicks);
    }

    @Test
    void everySlotOfACardOpensItInTheDrawnMenu() throws CommandSyntaxException
    {
        m_hasPack = true;
        allow();
        m_commands.run(m_anna, "hub");

        for (int slot : List.of(2, 3, 11, 12))
        {
            assertEquals(Material.PAPER, m_anna.getOpenInventory().getItem(slot).getType());
            m_anna.simulateInventoryClick(m_anna.getOpenInventory(), ClickType.LEFT, slot);
        }

        assertEquals(List.of(m_anna, m_anna, m_anna, m_anna), m_clicks);
        assertNull(m_anna.getOpenInventory().getTopInventory().getItem(SLOT));
    }

    @Test
    void theDrawnMenuCloses() throws CommandSyntaxException
    {
        m_hasPack = true;
        allow();
        m_commands.run(m_anna, "hub");

        m_anna.simulateInventoryClick(m_anna.getOpenInventory(), ClickType.LEFT, CLOSE_SLOT);

        assertFalse(isMenuOpen());
    }

    @Test
    void theConsoleOpensItForAPlayer() throws CommandSyntaxException
    {
        assertEquals(List.of(), m_commands.run(m_server.getConsoleSender(), "hub open Anna"));
        assertTrue(isMenuOpen());

        assertEquals(List.of("command.not-connected"), m_commands.run(m_server.getConsoleSender(), "hub open Nobody"));
        assertEquals(List.of("command.players-only"), m_commands.run(m_server.getConsoleSender(), "hub"));
    }

    @Test
    void aNewPlayerCanChooseTheNationLater() throws CommandSyntaxException
    {
        m_mustChoose = true;
        m_commands.run(m_server.getConsoleSender(), "hub open Anna");
        assertFalse(isMenuOpen());

        m_later.run();
        assertTrue(isMenuOpen());
    }

    @Test
    void aPlayerCannotOpenItAlone()
    {
        assertThrows(CommandSyntaxException.class, () -> m_commands.run(m_anna, "hub"));
        assertThrows(CommandSyntaxException.class, () -> m_commands.run(m_anna, "hub open Anna"));
    }

    @Test
    void theAuctionsAreAllowedOnlyDuringTheCommand()
    {
        m_server.getPluginManager().addPermission(new Permission(Auctions.PERMISSION, PermissionDefault.FALSE));
        List<Boolean> access = new ArrayList<>();
        m_server.getCommandMap().register("test", new Command("ah")
        {
            @Override
            public boolean execute(CommandSender _sender, String _label, String[] _arguments)
            {
                return access.add(_sender.hasPermission(Auctions.PERMISSION));
            }
        });
        int attachments = m_anna.getEffectivePermissions().size();

        new Auctions(m_plugin).open(m_anna);

        assertEquals(List.of(true), access);
        assertFalse(m_anna.hasPermission(Auctions.PERMISSION));
        assertEquals(attachments, m_anna.getEffectivePermissions().size());
    }
}
