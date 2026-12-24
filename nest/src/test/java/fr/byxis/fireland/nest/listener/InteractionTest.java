package fr.byxis.fireland.nest.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codisimus.plugins.phatloots.events.PrePlayerLootEvent;
import fr.byxis.fireland.nest.NestServer;
import fr.byxis.fireland.nest.TestNests;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.definition.NestKey;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.expedition.NestWorld;
import io.papermc.paper.math.Position;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Door;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class InteractionTest
{
    private static final Nest OPEN = TestNests.nest("crypte");
    private static final Nest CRYPT = new Nest("crypte", OPEN.name(), OPEN.icon(), OPEN.rating(), true, OPEN.opening(),
            List.of(), OPEN.reward(), new NestKey("latus_bunker_key", Position.block(8, 20, 8)), OPEN.hall(),
            OPEN.entrance(), OPEN.signals(), Map.of());

    private NestServer m_server;
    private KeyListener m_keys;
    private PlayerMock m_anna;
    private Expedition m_group;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new NestServer();
        m_keys = new KeyListener(m_server.expeditions(), new NestWorld(m_server.world()), m_server.items());
        m_anna = m_server.joinInside("Anna");
        m_group = m_server.open(CRYPT, m_anna);
        m_anna.getInventory().setItemInMainHand(m_server.items().create("latus_bunker_key", 2).orElseThrow());
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private Block door(World _world, int _x)
    {
        Block bottom = _world.getBlockAt(_x, 20, 8);
        for (Bisected.Half half : List.of(Bisected.Half.BOTTOM, Bisected.Half.TOP))
        {
            Door door = (Door) Material.IRON_DOOR.createBlockData();
            door.setHalf(half);
            bottom.getRelative(0, half == Bisected.Half.TOP ? 1 : 0, 0).setBlockData(door);
        }
        return bottom;
    }

    private boolean opens(Block _door)
    {
        ItemStack hand = m_anna.getInventory().getItemInMainHand();
        m_keys.onClick(new PlayerInteractEvent(m_anna, Action.RIGHT_CLICK_BLOCK, hand, _door, BlockFace.NORTH,
                EquipmentSlot.HAND));
        return ((Door) _door.getBlockData()).isOpen();
    }

    private int keysLeft()
    {
        return m_anna.getInventory().getItemInMainHand().getAmount();
    }

    @Test
    void theKeyOpensItsDoorOnceAndBreaks()
    {
        m_server.expeditions().start(m_group, Difficulty.ESCAPE);
        Block door = door(m_server.world(), 8);

        assertTrue(opens(door.getRelative(BlockFace.UP)));
        assertEquals(1, keysLeft());
        opens(door.getRelative(BlockFace.UP));
        assertEquals(1, keysLeft());
    }

    @Test
    void theKeyIsKeptBeforeTheStart()
    {
        assertFalse(opens(door(m_server.world(), 8)));
        assertEquals(2, keysLeft());
    }

    @Test
    void theKeyIsKeptOnAnotherDoorOrInAnotherWorld()
    {
        m_server.expeditions().start(m_group, Difficulty.ESCAPE);

        assertFalse(opens(door(m_server.world(), 12)));
        assertFalse(opens(door(m_server.overworld(), 8)));
        assertEquals(2, keysLeft());
    }

    @Test
    void anotherItemOpensNothing()
    {
        m_server.expeditions().start(m_group, Difficulty.ESCAPE);
        m_anna.getInventory().setItemInMainHand(new ItemStack(Material.SLIME_BALL));

        assertFalse(opens(door(m_server.world(), 8)));
    }

    @Test
    void theChestsAreBetterInAHardExpedition()
    {
        ChestListener chests = new ChestListener(m_server.expeditions(), TestNests.SETTINGS);
        PrePlayerLootEvent before = new PrePlayerLootEvent(m_anna, null, null, 1);
        chests.onChest(before);
        assertEquals(1, before.getLootingBonus());

        m_server.expeditions().start(m_group, Difficulty.DEADLY_EMBRACE);
        PrePlayerLootEvent during = new PrePlayerLootEvent(m_anna, null, null, 1);
        chests.onChest(during);
        assertEquals(3, during.getLootingBonus());
    }
}
