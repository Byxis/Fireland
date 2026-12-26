package fr.byxis.fireland.survival.backpack;

import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.items.CustomItem;
import fr.byxis.fireland.items.CustomItemProvider;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.survival.SurvivalSchema;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * A server with a belt, a backpack, some ammunition and a real database. What uses the database waits until {@link #runBackground}.
 */
final class BackpackServer implements AutoCloseable
{
    static final String POUCH = "pouch";
    static final String LIGHT = "light_backpack";
    static final BackpackSettings SETTINGS = new BackpackSettings(Map.of(POUCH, 5, LIGHT, 9), Set.of(POUCH));
    static final String AMMUNITION = "ammo_12_gauge";

    private static final Logger LOGGER = Logger.getAnonymousLogger();

    private final ServerMock m_server = MockBukkit.mock();
    private final Deque<Runnable> m_background = new ArrayDeque<>();
    private final Database m_database = TestDatabase.create();
    private final ItemCatalog m_items = new ItemCatalog(
            Map.of(POUCH, ItemCategory.BACKPACK, LIGHT, ItemCategory.BACKPACK, AMMUNITION, ItemCategory.AMMUNITION),
            List.of(new CustomItemProvider(Map.of(POUCH, define(POUCH), LIGHT, define(LIGHT), AMMUNITION,
                    new CustomItem(Material.WHEAT_SEEDS, 0, 64, Component.text(AMMUNITION), List.of())), LOGGER)));
    private Backpacks m_backpacks;
    private InventoryView m_bunkerChest;

    BackpackServer() throws SQLException
    {
        SurvivalSchema.migrate(new MigrationRunner(m_database, LOGGER));
        this.m_backpacks = create();
        m_server.getPluginManager().registerEvents(
                new BackpackListener(m_backpacks, view -> view.equals(m_bunkerChest), TestMessages.create()),
                MockBukkit.createMockPlugin());
    }

    private static CustomItem define(String _id)
    {
        return new CustomItem(Material.BUNDLE, 0, 1, Component.text(_id), List.of(Component.text("A backpack")));
    }

    private Backpacks create()
    {
        return new Backpacks(new BackpackRepository(m_database), new Background(m_background::add, Runnable::run, LOGGER),
                m_items, SETTINGS, TestMessages.create(), LOGGER);
    }

    /**
     * Read the backpacks as another start of the server would, from the database only.
     *
     * @return the backpacks, without any in memory
     */
    Backpacks restart()
    {
        return create();
    }

    Backpacks backpacks()
    {
        return m_backpacks;
    }

    Database database()
    {
        return m_database;
    }

    ServerMock get()
    {
        return m_server;
    }

    PlayerMock join(String _backpack)
    {
        PlayerMock player = m_server.addPlayer();
        player.getInventory().setItemInMainHand(create(_backpack));
        return player;
    }

    ItemStack create(String _id)
    {
        return m_items.create(_id, 1).orElseThrow();
    }

    void runBackground()
    {
        while (!m_background.isEmpty())
        {
            m_background.poll().run();
        }
    }

    PlayerInteractEvent click(PlayerMock _player, EquipmentSlot _hand)
    {
        PlayerInteractEvent event = new PlayerInteractEvent(_player, Action.RIGHT_CLICK_AIR,
                _player.getInventory().getItem(_hand), null, BlockFace.SELF, _hand);
        m_server.getPluginManager().callEvent(event);
        return event;
    }

    Inventory open(PlayerMock _player)
    {
        click(_player, EquipmentSlot.HAND);
        runBackground();
        return _player.getOpenInventory().getTopInventory();
    }

    void openBunkerChest(PlayerMock _player)
    {
        this.m_bunkerChest = _player.openInventory(m_server.createInventory(null, 27));
    }

    @Override
    public void close()
    {
        m_database.close();
        MockBukkit.unmock();
    }
}
