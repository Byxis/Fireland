package fr.byxis.fireland.economy.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.booster.Booster;
import fr.byxis.fireland.economy.booster.BoosterAnnouncer;
import fr.byxis.fireland.economy.booster.BoosterEndedEvent;
import fr.byxis.fireland.economy.booster.BoosterMenu;
import fr.byxis.fireland.economy.booster.BoosterMenuListener;
import fr.byxis.fireland.economy.booster.BoosterRepository;
import fr.byxis.fireland.economy.booster.BoosterStartedEvent;
import fr.byxis.fireland.economy.booster.Boosters;
import fr.byxis.fireland.economy.token.TokenCashier;
import fr.byxis.fireland.economy.token.TokensChangedEvent;
import java.sql.SQLException;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BoosterCommandTest
{
    private static final int ACTIVE = 0;
    private static final int FIRST_WAITING = 1;
    private static final int TOKENS = 8;
    private static final int LEVEL_ONE_ONE_HOUR = 20;
    private static final int LEVEL_THREE_FIVE_HOURS = 42;

    private EconomyServer m_server;
    private PlayerMock m_player;
    private PlayerMock m_admin;
    private Boosters m_boosters;
    private BoosterMenu m_menu;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_player = m_server.join("Anna");
        m_admin = m_server.join("Ben");
        m_server.allow(m_player, EconomyPermission.BOOSTER_VIEW);
        m_server.allow(m_admin, EconomyPermission.BOOSTER_MANAGE);
        m_boosters = new Boosters(new BoosterRepository(m_server.database().get()), m_server.background(),
                m_server.tokens(), m_server.events(), Clock.systemUTC(), EconomyServer.logger());
        m_menu = new BoosterMenu(m_boosters, new TokenCashier(m_server.tokens(), m_server.messages()),
                m_server.tokens(), m_server.players(), m_server.messages(), Clock.systemUTC());
        m_server.register(new BoosterCommand(m_server.commandSupport(), m_boosters, m_menu));
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void openShop()
    {
        m_menu.openShop(m_player, click -> click.player().closeInventory());
    }

    @Test
    void createsAndStopsAFreeBooster() throws CommandSyntaxException
    {
        assertThrows(CommandSyntaxException.class, () -> m_server.run(m_player, "booster create 1 1"));
        assertThrows(CommandSyntaxException.class, () -> m_server.run(m_admin, "booster create 4 1"));
        assertEquals(List.of("booster.none"), m_server.run(m_admin, "booster stop"));
        assertEquals(List.of("booster.created"), m_server.run(m_admin, "booster create 2 1"));
        assertEquals(2, m_boosters.active().orElseThrow().level().number());
        assertEquals(List.of("booster.stopped"), m_server.run(m_admin, "booster stop"));
        assertTrue(m_boosters.active().isEmpty());
    }

    @Test
    void showsTheLineToEveryone() throws CommandSyntaxException
    {
        m_server.run(m_player, "booster");
        assertEquals(List.of("booster.none"), EconomyServer.icon(m_player, ACTIVE));
        m_server.run(m_admin, "booster create 2 1");
        m_server.run(m_admin, "booster create 1 1");
        m_server.run(m_player, "booster");
        assertEquals(List.of("booster.active", "booster.buyer", "booster.remaining"),
                EconomyServer.icon(m_player, ACTIVE));
        assertEquals(List.of("booster.waiting", "booster.buyer"), EconomyServer.icon(m_player, FIRST_WAITING));
    }

    @Test
    void theResourcePackHasTheDrawings() throws CommandSyntaxException
    {
        openShop();
        assertEquals(Set.of(), ResourcePack.missingFor(m_player));

        m_server.run(m_admin, "booster create 2 1");
        m_server.run(m_admin, "booster create 1 1");
        m_server.run(m_player, "booster");
        assertEquals(Set.of(), ResourcePack.missingFor(m_player));
    }

    @Test
    void sellsABoosterFromTheShop()
    {
        m_server.tokens().give(m_player.getUniqueId(), 250, Reason.QUEST, "");
        openShop();
        EconomyServer.click(m_player, LEVEL_THREE_FIVE_HOURS, ClickType.LEFT);
        assertEquals(List.of("tokens.not-enough"), EconomyServer.read(m_player));

        EconomyServer.click(m_player, LEVEL_ONE_ONE_HOUR, ClickType.LEFT);
        assertEquals(List.of("tokens.paid", "booster.bought"), EconomyServer.read(m_player));
        assertEquals(Optional.of(150), m_server.tokens().balance(m_player.getUniqueId()));
        EconomyServer.click(m_player, LEVEL_ONE_ONE_HOUR, ClickType.LEFT);
        assertEquals(List.of("tokens.paid", "booster.queued"), EconomyServer.read(m_player));
        assertEquals(1, m_boosters.waiting().size());
    }

    @Test
    void cancelsAWaitingBoosterWithAShiftClick()
    {
        m_server.tokens().give(m_player.getUniqueId(), 200, Reason.QUEST, "");
        openShop();
        EconomyServer.click(m_player, LEVEL_ONE_ONE_HOUR, ClickType.LEFT);
        EconomyServer.click(m_player, LEVEL_ONE_ONE_HOUR, ClickType.LEFT);
        EconomyServer.read(m_player);

        EconomyServer.click(m_player, FIRST_WAITING, ClickType.LEFT);
        assertEquals(1, m_boosters.waiting().size());
        EconomyServer.click(m_player, FIRST_WAITING, ClickType.SHIFT_LEFT);
        assertEquals(List.of("booster.cancelled"), EconomyServer.read(m_player));
        assertEquals(Optional.of(100), m_server.tokens().balance(m_player.getUniqueId()));
        assertEquals(List.of(), EconomyServer.icon(m_player, FIRST_WAITING));
    }

    @Test
    void showsTheNewBalanceInTheOpenMenu() throws SQLException
    {
        m_server.database().hide("economy_tokens");
        m_server.tokens().connect(m_player.getUniqueId());
        openShop();
        assertEquals(List.of("tokens.unavailable"), EconomyServer.icon(m_player, TOKENS));

        m_server.database().show("economy_tokens");
        m_server.tokens().retryReads();
        new BoosterMenuListener(m_menu).onTokensChanged(
                new TokensChangedEvent(m_player.getUniqueId(), 200, 200, Reason.QUEST));
        assertEquals(List.of("tokens.balance"), EconomyServer.icon(m_player, TOKENS));
    }

    @Test
    void refusesToCancelABoosterThatJustStarted() throws CommandSyntaxException
    {
        m_server.run(m_admin, "booster create 2 1");
        m_server.tokens().give(m_player.getUniqueId(), 100, Reason.QUEST, "");
        openShop();
        EconomyServer.click(m_player, LEVEL_ONE_ONE_HOUR, ClickType.LEFT);
        EconomyServer.read(m_player);
        m_boosters.stop();

        EconomyServer.click(m_player, FIRST_WAITING, ClickType.SHIFT_LEFT);
        assertEquals(List.of("booster.too-late"), EconomyServer.read(m_player));
        assertEquals(Optional.of(0), m_server.tokens().balance(m_player.getUniqueId()));
    }

    @Test
    void givesTheTokensBackWhenTheBoosterCannotBeStored() throws SQLException
    {
        m_server.tokens().give(m_player.getUniqueId(), 100, Reason.QUEST, "");
        openShop();
        m_server.database().hide("economy_boosters");
        EconomyServer.click(m_player, LEVEL_ONE_ONE_HOUR, ClickType.LEFT);
        assertEquals(List.of("tokens.paid", "booster.refunded"), EconomyServer.read(m_player));
        assertEquals(Optional.of(100), m_server.tokens().balance(m_player.getUniqueId()));
    }

    @Test
    void announcesTheStartAndTheEnd() throws CommandSyntaxException
    {
        m_server.run(m_admin, "booster create 2 1");
        Booster booster = m_boosters.active().orElseThrow();
        BoosterAnnouncer announcer = new BoosterAnnouncer(m_server.players(), m_server.messages());
        announcer.onStart(new BoosterStartedEvent(booster));
        announcer.onEnd(new BoosterEndedEvent(booster));
        assertEquals(List.of("booster.started", "booster.ended"), EconomyServer.read(m_player));
    }
}
