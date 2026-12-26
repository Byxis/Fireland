package fr.byxis.fireland.world.heliport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuListener;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.Languages;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.economy.wallet.MemoryWallet;
import fr.byxis.fireland.world.ReaderPlayer;
import fr.byxis.fireland.world.TestLinks;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

class HeliportTest
{
    private static final int SECONDS = 15;
    private static final long TICKS_PER_SECOND = 20;
    private static final Map<Language, String> NAMES = Map.of(Language.FRENCH, "Sud", Language.ENGLISH, "South");
    private static final Destination SOUTH = destination("world");

    private final TestLinks m_links = new TestLinks();
    private final MemoryWallet m_wallet = new MemoryWallet();
    private final Languages m_languages = new Languages();
    private ServerMock m_server;
    private PluginMock m_plugin;
    private PlayerMock m_player;
    private Heliport m_heliport;
    private HeliportMenu m_menu;

    private static Destination destination(String _world)
    {
        return new Destination(NAMES, new Place(_world, 100.5, 80, -20.5, 0, 0), 500, Material.PAPER, 200, List.of(48, 49));
    }

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_plugin = MockBukkit.createMockPlugin();
        m_plugin.getLogger().setUseParentHandlers(false);
        m_server.addSimpleWorld("world");
        m_player = new ConnectedPlayer(m_server);
        m_server.addPlayer(m_player);
        m_player.setGameMode(GameMode.SURVIVAL);
        m_wallet.set(m_player, "500");
        Messages messages = TestMessages.create(m_languages);
        m_heliport = new Heliport(SECONDS, m_wallet, m_links.create(m_plugin, messages), messages, m_plugin.getLogger());
        m_menu = new HeliportMenu(List.of(SOUTH), m_heliport, messages);
        m_server.getPluginManager().registerEvents(new MenuListener(Runnable::run, player -> false), m_plugin);
        messages();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void waitFor(int _seconds)
    {
        m_server.getScheduler().performTicks(_seconds * TICKS_PER_SECOND);
    }

    private boolean hasArrived()
    {
        return m_player.getLocation().getX() == SOUTH.place().x();
    }

    private void assertStayedWithoutPaying(String _message)
    {
        assertFalse(hasArrived());
        assertEquals(List.of(), m_wallet.changes());
        assertEquals(_message, messages().getLast());
    }

    private List<String> messages()
    {
        List<String> texts = new ArrayList<>();
        for (Component text = m_player.nextComponentMessage(); text != null; text = m_player.nextComponentMessage())
        {
            texts.add(plain(text));
        }
        return texts;
    }

    private static String plain(Component _text)
    {
        return PlainTextComponentSerializer.plainText().serialize(_text).replace("prefix", "");
    }

    @Test
    void paysWhenThePlayerArrives()
    {
        m_heliport.leave(m_player, SOUTH);

        waitFor(SECONDS - 1);
        assertFalse(hasArrived());
        assertEquals(List.of(), m_wallet.changes());
        waitFor(2);

        assertTrue(hasArrived());
        assertEquals(List.of("-500 TRAVEL"), m_wallet.changes());
        assertEquals("heliport.paid", messages().getLast());
    }

    @Test
    void refusesAPlayerWithoutEnoughMoney()
    {
        m_wallet.set(m_player, "499.99");

        m_heliport.leave(m_player, SOUTH);

        assertStayedWithoutPaying("heliport.not-enough-money");
    }

    @Test
    void stopsWhenTheMoneyIsSpentDuringTheWait()
    {
        m_heliport.leave(m_player, SOUTH);
        waitFor(3);
        m_wallet.set(m_player, "0");

        waitFor(SECONDS);

        assertStayedWithoutPaying("heliport.not-enough-money");
    }

    @Test
    void stopsWhenAFightStarts()
    {
        m_heliport.leave(m_player, SOUTH);
        waitFor(3);
        m_links.fight(m_player);

        waitFor(SECONDS);

        assertStayedWithoutPaying("heliport.in-combat");
    }

    @Test
    void stopsWhenThePlayerIsInfected()
    {
        m_heliport.leave(m_player, SOUTH);
        waitFor(3);
        m_links.infect(m_player);

        waitFor(SECONDS);

        assertStayedWithoutPaying("heliport.infected");
    }

    @Test
    void doesNotPayWhenTheGameRefusesTheTeleport()
    {
        m_server.getPluginManager().registerEvents(new Listener()
        {
            @EventHandler
            void onTeleport(PlayerTeleportEvent _event)
            {
                _event.setCancelled(true);
            }
        }, m_plugin);

        m_heliport.leave(m_player, SOUTH);
        waitFor(SECONDS + 1);

        assertStayedWithoutPaying("travel.failed");
    }

    @Test
    void aSecondClickDoesNotPayTwice()
    {
        m_heliport.leave(m_player, SOUTH);
        m_heliport.leave(m_player, SOUTH);

        waitFor(SECONDS + 1);

        assertEquals(List.of("-500 TRAVEL"), m_wallet.changes());
    }

    @Test
    void isFreeAndImmediateInCreativeMode()
    {
        m_player.setGameMode(GameMode.CREATIVE);
        m_links.infect(m_player);

        m_heliport.leave(m_player, SOUTH);

        assertTrue(hasArrived());
        assertEquals(List.of(), m_wallet.changes());
    }

    @Test
    void saysThatADestinationWithoutWorldIsClosed()
    {
        m_heliport.leave(m_player, destination("islands"));

        assertStayedWithoutPaying("heliport.closed");
    }

    @Test
    void theMenuShowsTheNameInTheLanguageOfThePlayer()
    {
        m_player.setLocale(Locale.FRENCH);
        assertEquals("Sud", nameIn(m_menu.create(m_player)));

        m_player.setLocale(Locale.GERMAN);
        assertEquals("South", nameIn(m_menu.create(m_player)));
    }

    @Test
    void theMenuShowsTheNameInTheChosenLanguage()
    {
        m_player.setLocale(Locale.FRENCH);
        m_languages.follow(player -> Optional.of(Language.ENGLISH));

        assertEquals("South", nameIn(m_menu.create(m_player)));
    }

    private static String nameIn(Menu _menu)
    {
        ItemStack first = _menu.getInventory().getItem(48);
        assertEquals(first, _menu.getInventory().getItem(49));
        assertEquals(200, first.getItemMeta().getCustomModelData());
        return plain(first.getItemMeta().displayName());
    }

    @Test
    void aClickStartsTheTravelAndClosesTheMenu()
    {
        Location start = m_player.getLocation();
        m_menu.open(m_player);
        Inventory shown = m_player.getOpenInventory().getTopInventory();

        m_player.simulateInventoryClick(m_player.getOpenInventory(), 49);

        assertEquals(List.of(), shown.getViewers());
        assertEquals(start, m_player.getLocation());
        waitFor(SECONDS + 1);
        assertTrue(hasArrived());
    }

    private static final class ConnectedPlayer extends ReaderPlayer
    {
        private ConnectedPlayer(ServerMock _server)
        {
            super(_server);
        }

        @Override
        public boolean isConnected()
        {
            return isOnline();
        }
    }
}
