package fr.byxis.fireland.nest;

import fr.byxis.fireland.common.protection.Protections;
import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.items.ItemProvider;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.entry.Doorway;
import fr.byxis.fireland.nest.entry.EntryMessages;
import fr.byxis.fireland.nest.entry.EntryRules;
import fr.byxis.fireland.nest.expedition.Exits;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.expedition.GroupMessages;
import fr.byxis.fireland.nest.expedition.NestWorld;
import fr.byxis.fireland.nest.expedition.Revivals;
import fr.byxis.fireland.nest.reward.CompletionRepository;
import fr.byxis.fireland.nest.reward.Completions;
import fr.byxis.fireland.nest.reward.Rewards;
import fr.byxis.fireland.nest.wave.Monsters;
import fr.byxis.fireland.nest.wave.WaveSpawner;
import io.papermc.paper.math.FinePosition;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.ItemMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/**
 * A server with the services of the nests, for the tests. What the other modules give can be changed by each test. This class
 * contains no test.
 */
public final class NestServer implements AutoCloseable
{
    private static final int LOWEST = -64;
    private static final int HIGHEST = 320;
    private static final NamespacedKey ITEM = new NamespacedKey("test", "item");

    private final EconomyServer m_server;
    private final TestClock m_clock = new TestClock();
    private final List<UUID> m_monsters = new ArrayList<>();
    private final List<String> m_given = new ArrayList<>();
    private final List<Item> m_drops = new ArrayList<>();
    private final Set<UUID> m_faction = new HashSet<>();
    private final Set<Player> m_fighters = new HashSet<>();
    private final WorldMock m_overworld;
    private final WorldMock m_world;
    private final ItemCatalog m_items;
    private final NestLinks m_links;
    private final SessionStore<Completions> m_completions;
    private final WaveSpawner m_waves;
    private final Rewards m_rewards;
    private final ExpeditionService m_expeditions;
    private final Doorway m_doorway;
    private boolean m_isBloodMoon;

    /**
     * Start the server.
     *
     * @throws SQLException if the database cannot be created
     */
    public NestServer() throws SQLException
    {
        this.m_server = new EconomyServer();
        this.m_overworld = m_server.get().addSimpleWorld("world");
        this.m_world = new DropWorld();
        m_world.setName("essaim");
        m_server.get().addWorld(m_world);
        NestSchema.migrate(new MigrationRunner(m_server.database().get(), EconomyServer.logger()));
        this.m_completions = m_server.sessions().add(new CompletionRepository(m_server.database().get()));
        this.m_items = new ItemCatalog(Map.of(TestNests.REWARD.item(), ItemCategory.values()[0],
                "latus_bunker_key", ItemCategory.values()[0]), List.of(new FakeItems()));
        this.m_links = new NestLinks(new Protections(m_server.messages(), m_clock),
                uuid -> m_faction.contains(uuid) ? m_faction : Set.of(), player -> 10,
                m_fighters::contains, () -> m_isBloodMoon, player -> new Location(m_overworld, 0, 70, 0),
                (player, points) -> m_given.add(player.getName() + " " + points), this::allow);
        this.m_waves = new WaveSpawner(TestNests.SETTINGS.sizes(), new FakeMonsters(), line ->
        {
        }, EconomyServer.logger());
        NestWorld world = new NestWorld("essaim");
        this.m_rewards = new Rewards(m_completions, m_server.tokens(), m_items, m_links, TestNests.SETTINGS,
                EconomyServer.logger());
        this.m_expeditions = new ExpeditionService(TestNests.SETTINGS, world, m_waves, m_rewards,
                new Exits(m_links.respawnOf(), m_links.protections(), EconomyServer.logger()),
                new Revivals(m_server.plugin(), TestNests.SETTINGS.revivalPermission()),
                new GroupMessages(m_server.messages()), m_server.events(), m_links.isBloodMoon(), m_clock);
        this.m_doorway = new Doorway(m_expeditions, new EntryRules(TestNests.SETTINGS.cooldown()), world,
                new Travels(m_server.plugin(), m_server.messages()), m_rewards, m_items, m_links,
                new EntryMessages(m_server.messages(), m_items), m_clock);
    }

    /**
     * Connect a member of the faction, in the overworld, who may enter the crypt.
     *
     * @param _name the name
     * @return the player
     */
    public PlayerMock join(String _name)
    {
        PlayerMock player = m_server.join(new ConnectedPlayer(m_server.get(), _name));
        player.teleport(new Location(m_overworld, 10, 64, 10));
        allow(player, NestPermission.accessTo("crypte"));
        allow(player, TestNests.SETTINGS.revivalPermission());
        m_given.clear();
        m_faction.add(player.getUniqueId());
        EconomyServer.read(player);
        return player;
    }

    /**
     * Connect a player who is in the world of the nests.
     *
     * @param _name the name
     * @return the player
     */
    public PlayerMock joinInside(String _name)
    {
        PlayerMock player = join(_name);
        player.teleport(new Location(m_world, 0.5, 20, 0.5));
        return player;
    }

    /**
     * Turn a player towards an entity.
     *
     * @param _player a player of {@link #join(String)}
     * @param _target the entity in front of them
     */
    public static void lookAt(Player _player, Entity _target)
    {
        ((ConnectedPlayer) _player).m_target = _target;
    }

    /**
     * Create a group in the hall.
     *
     * @param _nest    the nest
     * @param _leader  the leader
     * @param _members the other members
     * @return the group
     */
    public Expedition open(Nest _nest, Player _leader, Player... _members)
    {
        m_expeditions.open(_leader, _nest);
        Expedition group = m_expeditions.in(_nest.id()).orElseThrow();
        for (Player member : _members)
        {
            m_expeditions.join(member, group);
        }
        return group;
    }

    /**
     * Give a permission to a player.
     *
     * @param _player     the player
     * @param _permission the permission
     */
    public void allow(Player _player, String _permission)
    {
        m_given.add(_player.getName() + " " + _permission);
        _player.addAttachment(m_server.plugin(), _permission, true);
    }

    /**
     * Get the published events of a kind.
     *
     * @param _type the kind
     * @param <T>   the type of the events
     * @return the events, from the first to the last
     */
    public <T extends Event> List<T> events(Class<T> _type)
    {
        return m_server.events().events().stream().filter(_type::isInstance).map(_type::cast).toList();
    }

    /**
     * Get the server with its economy.
     *
     * @return the server with its economy
     */
    public EconomyServer economy()
    {
        return m_server;
    }

    /**
     * Get the clock of every service.
     *
     * @return the clock of every service
     */
    public TestClock clock()
    {
        return m_clock;
    }

    /**
     * Get the monsters that are alive.
     *
     * @return the monsters that are alive
     */
    public List<UUID> monsters()
    {
        return m_monsters;
    }

    /**
     * Get the experience and the permissions that were given.
     *
     * @return the experience and the permissions that were given
     */
    public List<String> given()
    {
        return m_given;
    }

    /**
     * Get the items on the ground.
     *
     * @return the items on the ground
     */
    public List<Item> drops()
    {
        return m_drops;
    }

    /**
     * Get the members of the only faction, which can be changed.
     *
     * @return the members of the only faction, which can be changed
     */
    public Set<UUID> faction()
    {
        return m_faction;
    }

    /**
     * Get the players in combat, which can be changed.
     *
     * @return the players in combat, which can be changed
     */
    public Set<Player> fighters()
    {
        return m_fighters;
    }

    /**
     * Get the world of the entrances.
     *
     * @return the world of the entrances
     */
    public WorldMock overworld()
    {
        return m_overworld;
    }

    /**
     * Get the world of the nests.
     *
     * @return the world of the nests
     */
    public WorldMock world()
    {
        return m_world;
    }

    /**
     * Get the items.
     *
     * @return the items
     */
    public ItemCatalog items()
    {
        return m_items;
    }

    /**
     * Get what the other modules give.
     *
     * @return what the other modules give
     */
    public NestLinks links()
    {
        return m_links;
    }

    /**
     * Get the successes of the connected players.
     *
     * @return the successes of the connected players
     */
    public SessionStore<Completions> completions()
    {
        return m_completions;
    }

    /**
     * Get the waves.
     *
     * @return the waves
     */
    public WaveSpawner waves()
    {
        return m_waves;
    }

    /**
     * Get the rewards.
     *
     * @return the rewards
     */
    public Rewards rewards()
    {
        return m_rewards;
    }

    /**
     * Get the players that nothing can hurt.
     *
     * @return the players that nothing can hurt
     */
    public Protections protections()
    {
        return m_links.protections();
    }

    /**
     * Get the groups.
     *
     * @return the groups
     */
    public ExpeditionService expeditions()
    {
        return m_expeditions;
    }

    /**
     * Get the ways in.
     *
     * @return the ways in
     */
    public Doorway doorway()
    {
        return m_doorway;
    }

    /**
     * Raise or set the blood moon.
     *
     * @param _isUp whether it is up
     */
    public void setBloodMoon(boolean _isUp)
    {
        m_isBloodMoon = _isUp;
    }

    @Override
    public void close()
    {
        m_server.close();
    }

    private static final class ConnectedPlayer extends PlayerMock
    {
        private Entity m_target;

        ConnectedPlayer(ServerMock _server, String _name)
        {
            super(_server, _name);
        }

        @Override
        public boolean isConnected()
        {
            return isOnline();
        }

        @Override
        public Entity getTargetEntity(int _reach, boolean _throughBlocks)
        {
            return m_target;
        }
    }

    private final class FakeMonsters implements Monsters
    {
        @Override
        public Optional<UUID> spawn(String _type, FinePosition _at)
        {
            m_monsters.add(UUID.randomUUID());
            return Optional.of(m_monsters.getLast());
        }

        @Override
        public void remove(UUID _monster)
        {
            m_monsters.remove(_monster);
        }
    }

    private static final class FakeItems implements ItemProvider
    {
        @Override
        public Optional<ItemStack> create(String _id)
        {
            ItemStack item = new ItemStack(Material.SLIME_BALL);
            item.editMeta(meta -> meta.getPersistentDataContainer().set(ITEM, PersistentDataType.STRING, _id));
            return Optional.of(item);
        }

        @Override
        public Optional<String> identify(ItemStack _item)
        {
            return Optional.ofNullable(_item.getPersistentDataContainer().get(ITEM, PersistentDataType.STRING));
        }
    }

    private final class DropWorld extends WorldMock
    {
        DropWorld()
        {
            super(Material.STONE, LOWEST, HIGHEST, 0);
        }

        @Override
        public Item dropItem(Location _at, ItemStack _item)
        {
            OwnedItem item = new OwnedItem(m_server.get(), _item);
            item.setLocation(_at);
            m_server.get().registerEntity(item);
            m_drops.add(item);
            return item;
        }
    }

    private static final class OwnedItem extends ItemMock
    {
        private UUID m_owner;

        OwnedItem(ServerMock _server, ItemStack _item)
        {
            super(_server, UUID.randomUUID(), _item);
        }

        @Override
        public void setOwner(UUID _owner)
        {
            m_owner = _owner;
        }

        @Override
        public UUID getOwner()
        {
            return m_owner;
        }
    }
}
