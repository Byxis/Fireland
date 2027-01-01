package fr.byxis.fireland.trade.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.event.RecordingEventPublisher;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.trade.NamedItems;
import java.sql.SQLException;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ManualListenerTest
{
    private EconomyServer m_server;
    private PlayerMock m_anna;
    private NamedItems m_items;
    private final Map<UUID, Workbench> m_benches = new HashMap<>();

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_items = new NamedItems(Set.of("manual_artisan"));
        ItemCatalog catalog = new ItemCatalog(Map.of("manual_artisan", ItemCategory.EQUIPMENT), List.of(m_items));
        Workbenches benches = new Workbenches()
        {
            @Override
            public Optional<Workbench> find(UUID _player)
            {
                return Optional.ofNullable(m_benches.get(_player));
            }

            @Override
            public Workbench update(UUID _player, UnaryOperator<Workbench> _change)
            {
                Workbench changed = _change.apply(m_benches.getOrDefault(_player, Workbench.EMPTY));
                m_benches.put(_player, changed);
                return changed;
            }
        };
        Workshop workshop = new Workshop(Map.of(), catalog, benches, new BreakRisk(0, new Random(1)),
                InstantSource.system(), (player, purchase, deliver) -> deliver.run(), new RecordingEventPublisher());
        m_server.get().getPluginManager().registerEvents(new ManualListener(workshop, catalog, m_server.messages()),
                m_server.plugin());
        m_anna = m_server.join("Anna");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void rightClick()
    {
        ItemStack held = m_anna.getInventory().getItemInMainHand();
        m_server.get().getPluginManager().callEvent(new PlayerInteractEvent(m_anna, Action.RIGHT_CLICK_AIR, held, null,
                BlockFace.SELF, EquipmentSlot.HAND));
    }

    @Test
    void readsTheManualInTheHand()
    {
        m_anna.getInventory().setItemInMainHand(m_items.create("manual_artisan").orElseThrow().asQuantity(2));

        rightClick();

        assertEquals(Set.of(Manual.ARTISAN), m_benches.get(m_anna.getUniqueId()).manuals());
        assertEquals(1, m_anna.getInventory().getItemInMainHand().getAmount());
        assertTrue(EconomyServer.read(m_anna).contains("workshop.manual.read"));
    }

    @Test
    void keepsTheSecondOne()
    {
        m_anna.getInventory().setItemInMainHand(m_items.create("manual_artisan").orElseThrow().asQuantity(2));
        rightClick();
        EconomyServer.read(m_anna);

        rightClick();

        assertEquals(1, m_anna.getInventory().getItemInMainHand().getAmount());
        assertTrue(EconomyServer.read(m_anna).contains("workshop.manual.already-read"));
    }
}
