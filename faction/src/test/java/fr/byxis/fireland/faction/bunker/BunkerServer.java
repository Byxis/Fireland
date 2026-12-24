package fr.byxis.fireland.faction.bunker;

import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.token.TokenCashier;
import fr.byxis.fireland.faction.FactionServer;
import fr.byxis.fireland.faction.bunker.listener.BunkerListener;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.items.ItemProvider;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * Give the tests a server with the services of the bunkers and the shipped file. The blocks are only written in a list. This
 * class contains no test.
 */
public final class BunkerServer implements AutoCloseable
{
    private static final Map<String, Material> ITEMS = Map.of("steak", Material.COOKED_BEEF, "scrap",
            Material.NETHERITE_SCRAP, "gunpowder", Material.GUNPOWDER, "weapon_repair_kit", Material.IRON_INGOT,
            "medicine", Material.HONEYCOMB, "painkillers", Material.WHEAT_SEEDS, "berserker_serum", Material.POTION);

    private final FactionServer m_factions;
    private final List<String> m_built = new ArrayList<>();
    private final Set<String> m_missingSkins = new HashSet<>();
    private final Set<UUID> m_unsafe = new HashSet<>();
    private final Set<UUID> m_fighting = new HashSet<>();
    private final Deque<Runnable> m_scheduled = new ArrayDeque<>();
    private final Deque<Runnable> m_builds = new ArrayDeque<>();
    private final World m_world;
    private final World m_bunkerWorld;
    private final BunkerRules m_rules;
    private final BunkerRepository m_repository;
    private int m_replayed;
    private boolean m_isBroken;
    private boolean m_isSlow;
    private boolean m_hasItems = true;
    private Services m_services;

    /**
     * Start the server.
     *
     * @param _folder where the files are created
     * @throws SQLException if the database cannot be created
     */
    public BunkerServer(Path _folder) throws SQLException
    {
        this.m_factions = new FactionServer(_folder);
        this.m_world = economy().get().addSimpleWorld("world");
        this.m_bunkerWorld = economy().get().addSimpleWorld("bunker");
        this.m_rules = BunkerRules.load(_folder, getClass().getClassLoader(), m_factions.rules(), ITEMS::containsKey);
        this.m_repository = new BunkerRepository(economy().database().get());
        restart();
    }

    /**
     * Forget what is in memory and read the database again, as after a crash.
     */
    public void restart()
    {
        if (m_services != null)
        {
            HandlerList.unregisterAll(m_services.listener());
        }
        m_scheduled.clear();
        m_builds.clear();
        Bunkers bunkers = new Bunkers(m_rules, m_factions.clock());
        BunkerSites sites = new BunkerSites(new ListBuilder());
        BunkerChests chests = new BunkerChests(EconomyServer.logger());
        Visits visits = new Visits(m_factions.factions(), bunkers, m_rules, sites,
                new BunkerAccess(player -> !m_unsafe.contains(player.getUniqueId()),
                        player -> m_fighting.contains(player.getUniqueId())), m_factions.texts());
        BunkerWorks works = new BunkerWorks(bunkers, sites, visits, (delay, action) -> m_scheduled.add(action));
        BunkerUpgrades upgrades = new BunkerUpgrades(m_factions.factions(), bunkers, m_rules, sites, works,
                m_factions.treasury(), new TokenCashier(economy().tokens(), economy().messages()), economy().tokens(),
                economy().events());
        BunkerSkins skins = new BunkerSkins(bunkers, m_rules, sites, works, visits);
        BunkerMachines machines = new BunkerMachines(bunkers, visits, items());
        BunkerActions actions = new BunkerActions(m_factions.factions(), bunkers, m_rules, visits, works, upgrades,
                skins, machines, chests, m_factions.texts(), m_factions.confirmation());
        BunkerSaver saver = new BunkerSaver(m_repository, bunkers, chests, visits, economy().background(),
                EconomyServer.logger());
        BunkerListener listener = new BunkerListener(visits, new BunkerDisbander(bunkers, sites, chests, visits), saver,
                m_factions.texts());
        m_services = new Services(bunkers, sites, chests, visits, upgrades, skins, machines, actions, saver, listener);
        saver.load();
        economy().get().getPluginManager().registerEvents(listener, economy().plugin());
    }

    /**
     * Get the server of the factions.
     *
     * @return the server
     */
    public FactionServer factions()
    {
        return m_factions;
    }

    /**
     * Get the server of the economy.
     *
     * @return the server
     */
    public EconomyServer economy()
    {
        return m_factions.economy();
    }

    /**
     * Get the services that are in memory now.
     *
     * @return the services
     */
    public Services services()
    {
        return m_services;
    }

    /**
     * Get the shipped rules.
     *
     * @return the rules
     */
    public BunkerRules rules()
    {
        return m_rules;
    }

    /**
     * Get the catalog of the items that the machines make.
     *
     * @return the catalog
     */
    public ItemCatalog items()
    {
        return new ItemCatalog(ITEMS.keySet().stream()
                .collect(Collectors.toMap(id -> id, id -> ItemCategory.MATERIAL)),
                List.of(new ItemProvider()
                {
                    @Override
                    public Optional<ItemStack> create(String _id)
                    {
                        return m_hasItems
                                ? Optional.of(MenuIcon.of(ITEMS.get(_id), Component.text(_id))) : Optional.empty();
                    }

                    @Override
                    public Optional<String> identify(ItemStack _item)
                    {
                        return Optional.empty();
                    }
                }));
    }

    /**
     * Connect a player in the main world.
     *
     * @param _name the name
     * @return the player
     */
    public PlayerMock join(String _name)
    {
        PlayerMock player = m_factions.join(_name);
        player.teleport(new Location(m_world, 10, 64, 20, 90, 0));
        return player;
    }

    /**
     * Create a faction that can have a bunker, and enter it.
     *
     * @param _leader  the leader, who is inside at the end
     * @param _name    the name of the faction
     * @param _members the members, who stay outside
     */
    public void settle(PlayerMock _leader, String _name, PlayerMock... _members)
    {
        m_factions.found(_leader, _name, _members);
        m_factions.set(_leader, 8, 38000);
        m_services.actions().enter(_leader);
    }

    /**
     * Get the bunker of the faction of a player.
     *
     * @param _member the member
     * @return the bunker
     */
    public Bunker bunkerOf(PlayerMock _member)
    {
        return m_services.bunkers().find(m_factions.factionOf(_member).id()).orElseThrow();
    }

    /**
     * Change the level of a bunker without any rule.
     *
     * @param _member a member
     * @param _level  the level
     */
    public void setLevel(PlayerMock _member, int _level)
    {
        m_services.bunkers().put(bunkerOf(_member).withLevel(_level, m_rules, m_services.bunkers().now()));
    }

    /**
     * Give tokens to a player.
     *
     * @param _player the player
     * @param _amount the tokens
     */
    public void giveTokens(PlayerMock _player, int _amount)
    {
        economy().tokens().adjust(_player.getUniqueId(), _amount, null, false, result ->
        {
        });
    }

    /**
     * Get the tokens of a player.
     *
     * @param _player the player
     * @return the balance
     */
    public int tokensOf(PlayerMock _player)
    {
        return economy().tokens().balance(_player.getUniqueId()).orElseThrow();
    }

    /**
     * Run what waits for the end of the warning.
     */
    public void finishWorks()
    {
        while (!m_scheduled.isEmpty())
        {
            m_scheduled.remove().run();
        }
    }

    /**
     * Make the next builds wait for {@link #finishBuilds()}, as on a real server.
     */
    public void slowBuilds()
    {
        m_isSlow = true;
    }

    /**
     * End the builds that are asked.
     */
    public void finishBuilds()
    {
        while (!m_builds.isEmpty())
        {
            m_builds.remove().run();
        }
    }

    /**
     * Let the time pass.
     *
     * @param _duration how long
     */
    public void wait(Duration _duration)
    {
        m_factions.wait(_duration);
    }

    /**
     * Send the published events to the listeners.
     */
    public void replay()
    {
        List<Event> events = economy().events().events();
        List<Event> last = List.copyOf(events.subList(m_replayed, events.size()));
        m_replayed = events.size();
        last.forEach(economy().get().getPluginManager()::callEvent);
    }

    /**
     * Get what was built and erased.
     *
     * @return the look, the level and the place of each work
     */
    public List<String> built()
    {
        return m_built;
    }

    /**
     * Remove the schematics of a look.
     *
     * @param _skin the look
     */
    public void hideSkin(String _skin)
    {
        m_missingSkins.add(_skin);
    }

    /**
     * Make every schematic unusable.
     */
    public void breakSchematics()
    {
        m_isBroken = true;
    }

    /**
     * Remove the plugin that creates the items.
     */
    public void removeItems()
    {
        m_hasItems = false;
    }

    /**
     * Put a player out of the safe zones.
     *
     * @param _player the player
     */
    public void endanger(Player _player)
    {
        m_unsafe.add(_player.getUniqueId());
    }

    /**
     * Put a player in a fight.
     *
     * @param _player the player
     */
    public void fight(Player _player)
    {
        m_fighting.add(_player.getUniqueId());
    }

    /**
     * Tell whether a player is in the world of the bunkers.
     *
     * @param _player the player
     * @return true if they are
     */
    public boolean isInBunkerWorld(Player _player)
    {
        return _player.getWorld().equals(m_bunkerWorld);
    }

    @Override
    public void close()
    {
        m_factions.close();
    }

    /**
     * The services of the bunkers.
     *
     * @param bunkers  the bunkers
     * @param sites    the blocks
     * @param chests   the chests
     * @param visits   who is inside
     * @param upgrades sells the levels
     * @param skins    changes the looks
     * @param machines gives what the machines made
     * @param actions  what the players do
     * @param saver    saves everything
     * @param listener follows the players
     */
    public record Services(Bunkers bunkers, BunkerSites sites, BunkerChests chests, Visits visits,
            BunkerUpgrades upgrades, BunkerSkins skins, BunkerMachines machines, BunkerActions actions, BunkerSaver saver,
            BunkerListener listener)
    {
    }

    private final class ListBuilder implements BunkerBuilder
    {
        @Override
        public boolean has(String _skin, int _level)
        {
            return !m_missingSkins.contains(_skin);
        }

        @Override
        public void build(Bunker _bunker, Consumer<Optional<Location>> _onBuilt)
        {
            m_built.add(_bunker.skin() + _bunker.level() + "@" + _bunker.place());
            m_builds.add(() -> _onBuilt.accept(
                    m_isBroken ? Optional.empty() : Optional.of(new Location(m_bunkerWorld, 0, 64, 0))));
            if (!m_isSlow)
            {
                finishBuilds();
            }
        }

        @Override
        public void erase(Bunker _bunker)
        {
            m_built.add("erased@" + _bunker.place());
        }
    }
}
