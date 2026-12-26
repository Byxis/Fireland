package fr.byxis.fireland.survival;

import fr.byxis.fireland.core.event.RecordingEventPublisher;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import fr.byxis.fireland.core.session.SessionListener;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemProvider;
import fr.byxis.fireland.survival.infection.ArmorProtection;
import fr.byxis.fireland.survival.infection.InfectionKind;
import fr.byxis.fireland.survival.infection.InfectionRules;
import fr.byxis.fireland.survival.infection.InfectionSettings;
import fr.byxis.fireland.survival.infection.InfectionStatus;
import fr.byxis.fireland.survival.infection.Infections;
import fr.byxis.fireland.survival.thirst.Thirst;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * Give the tests a server with the shipped files, a chosen hour, chosen dice and no database. This class contains no test.
 */
public final class SurvivalServer implements AutoCloseable
{
    private static final Map<String, Material> ITEMS = Map.of(
            "antidote_syringe", Material.WHEAT_SEEDS,
            "antifungal_syringe", Material.WHEAT_SEEDS,
            "prototype_vaccine", Material.WHEAT_SEEDS,
            "berserker_serum", Material.WHEAT_SEEDS,
            "combat_stimulant", Material.WHEAT_SEEDS,
            "gas_mask", Material.BROWN_DYE,
            "night_vision_goggles", Material.RED_DYE);

    private final ServerMock m_server = MockBukkit.mock();
    private final Messages m_messages = TestMessages.create();
    private final RecordingEventPublisher m_events = new RecordingEventPublisher();
    private final Sessions m_sessions = new Sessions(m_events, Logger.getLogger("test"));
    private final SessionStore<InfectionStatus> m_infected = m_sessions.add(new MemoryRepository());
    private final InfectionSettings m_settings = InfectionSettings.from(shippedFile("infections.yml"));
    private final InfectionRules m_rules = new InfectionRules(m_settings, () -> SurvivalServer.this.m_dice);
    private final Infections m_infections = new Infections(m_infected, m_rules,
            ArmorProtection.from(shippedFile("armor.yml")), m_events, m_messages, () -> SurvivalServer.this.m_now);
    private final SessionStore<Thirst> m_thirst = m_sessions.add(new FullGauge());
    private double m_dice;
    private Instant m_now = Instant.parse("2027-01-01T12:00:00Z");

    /**
     * Read a file that the plugin ships.
     *
     * @param _name its name
     * @return its content
     */
    public static YamlConfiguration shippedFile(String _name)
    {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
                SurvivalServer.class.getClassLoader().getResourceAsStream(_name), StandardCharsets.UTF_8));
    }

    /**
     * Get the server.
     *
     * @return the server
     */
    public ServerMock get()
    {
        return m_server;
    }

    /**
     * Get texts that are only their path.
     *
     * @return the texts
     */
    public Messages messages()
    {
        return m_messages;
    }

    /**
     * Get the published events.
     *
     * @return the recorder
     */
    public RecordingEventPublisher events()
    {
        return m_events;
    }

    /**
     * Get the values of the shipped file.
     *
     * @return the settings
     */
    public InfectionSettings settings()
    {
        return m_settings;
    }

    /**
     * Get the rules of the infection.
     *
     * @return the rules
     */
    public InfectionRules rules()
    {
        return m_rules;
    }

    /**
     * Get the infections.
     *
     * @return the service
     */
    public Infections infections()
    {
        return m_infections;
    }

    /**
     * Get the thirst of the connected players. It starts full.
     *
     * @return the store
     */
    public SessionStore<Thirst> thirst()
    {
        return m_thirst;
    }

    /**
     * Get the infection of a player.
     *
     * @param _player the player
     * @return the infection, or empty if the player is healthy
     */
    public Optional<InfectionKind> infectionOf(PlayerMock _player)
    {
        return m_infections.find(_player.getUniqueId()).map(infection -> infection.kind());
    }

    /**
     * Choose what the dice give from now on.
     *
     * @param _dice a number from 0 included to 1 excluded
     */
    public void throwDice(double _dice)
    {
        m_dice = _dice;
    }

    /**
     * Get the current time of the server.
     *
     * @return the time
     */
    public Instant now()
    {
        return m_now;
    }

    /**
     * Move the clock forward.
     *
     * @param _duration how much
     */
    public void waitFor(Duration _duration)
    {
        m_now = m_now.plus(_duration);
    }

    /**
     * Connect a player in survival mode.
     *
     * @param _name the name
     * @return the player
     */
    public PlayerMock join(String _name)
    {
        PlayerMock player = m_server.addPlayer(_name);
        SessionListener listener = new SessionListener(m_sessions, m_messages, Logger.getLogger("test"));
        InetAddress address = InetAddress.getLoopbackAddress();
        listener.onPreLogin(new AsyncPlayerPreLoginEvent(_name, address, address, player.getUniqueId(), false,
                m_server.createProfile(player.getUniqueId(), _name), "localhost", null));
        listener.onJoin(new PlayerJoinEvent(player, Component.empty()));
        return player;
    }

    /**
     * Read the messages that a player received since the last call.
     *
     * @param _player the player
     * @return the paths of the texts
     */
    public static List<String> read(PlayerMock _player)
    {
        List<String> received = new ArrayList<>();
        for (Component text = _player.nextComponentMessage(); text != null; text = _player.nextComponentMessage())
        {
            received.add(PlainTextComponentSerializer.plainText().serialize(text).replaceFirst("^prefix", ""));
        }
        return received;
    }

    /**
     * Get a catalog with the items of this module.
     *
     * @return the catalog
     */
    public ItemCatalog items()
    {
        NamespacedKey key = new NamespacedKey("test", "id");
        return new ItemCatalog(Map.of(), List.of(new ItemProvider()
        {
            @Override
            public Optional<ItemStack> create(String _id)
            {
                return Optional.empty();
            }

            @Override
            public Optional<String> identify(ItemStack _item)
            {
                return Optional.ofNullable(_item.getPersistentDataContainer().get(key, PersistentDataType.STRING));
            }
        }));
    }

    /**
     * Create an item that the catalog recognizes.
     *
     * @param _id     its identifier
     * @param _amount how many
     * @return the item
     */
    public static ItemStack item(String _id, int _amount)
    {
        ItemStack item = ItemStack.of(ITEMS.get(_id), _amount);
        item.editMeta(meta -> meta.getPersistentDataContainer()
                .set(new NamespacedKey("test", "id"), PersistentDataType.STRING, _id));
        return item;
    }

    @Override
    public void close()
    {
        m_sessions.close();
        MockBukkit.unmock();
    }

    private static final class MemoryRepository implements PlayerDataRepository<InfectionStatus>
    {
        private final Map<UUID, InfectionStatus> m_saved = new HashMap<>();

        @Override
        public InfectionStatus load(UUID _uuid)
        {
            return m_saved.getOrDefault(_uuid, InfectionStatus.HEALTHY);
        }

        @Override
        public void save(UUID _uuid, InfectionStatus _data)
        {
            m_saved.put(_uuid, _data);
        }
    }

    private static final class FullGauge implements PlayerDataRepository<Thirst>
    {
        @Override
        public Thirst load(UUID _uuid)
        {
            return Thirst.FULL;
        }

        @Override
        public void save(UUID _uuid, Thirst _data)
        {
        }
    }
}
