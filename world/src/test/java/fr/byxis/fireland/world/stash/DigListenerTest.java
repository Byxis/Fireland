package fr.byxis.fireland.world.stash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.world.ClickPause;
import fr.byxis.fireland.world.StashSettings;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Item;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class DigListenerTest
{
    private static final int SECONDS = 6;
    private static final long DIGGING_TICKS = SECONDS * 20;
    private static final int USES = 20;
    private static final int WEAR = 13;
    private static final StashSettings SETTINGS = new StashSettings(Map.of("world", new StashArea(1, 1000)), 100, 64,
            Set.of(Material.GRASS_BLOCK), "shovel", USES, SECONDS, 30, MemoryStashes.OLD_AGE,
            Duration.ofDays(5), List.of(new Find("marble", 100, Map.of("marble", 1))),
            List.of(new Find("treasure", 100, Map.of("marble", 9))));

    private final MemoryStashes m_stored = new MemoryStashes();
    private final Stashes m_stashes = m_stored.open();
    private final List<String> m_dug = new ArrayList<>();
    private final List<String> m_noises = new ArrayList<>();
    private ServerMock m_server;
    private WorldMock m_world;
    private Block m_ground;
    private StashPlace m_place;
    private PlayerMock m_player;
    private Marks m_marks;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        PluginMock plugin = MockBukkit.createMockPlugin();
        m_world = m_server.addSimpleWorld("world");
        m_ground = m_world.getBlockAt(8, 3, 8);
        m_place = StashPlace.of(m_ground);
        m_world.loadChunk(m_ground.getChunk());
        m_stashes.add(m_place);
        m_marks = new Marks(m_stashes);
        m_marks.refresh();
        Messages messages = TestMessages.create();
        ItemCatalog items = TestItems.catalog(Map.of("shovel", Material.IRON_SHOVEL, "marble", Material.HEART_OF_THE_SEA));
        Diggings diggings = new Diggings(plugin, SETTINGS, m_stashes, m_marks, items,
                (player, distance) -> m_noises.add(player.getName() + " " + distance), messages);
        m_server.getPluginManager().registerEvents(new DigListener(m_stashes, diggings, messages, new ClickPause(plugin)),
                plugin);
        m_server.getPluginManager().registerEvents(new DugRecorder(), plugin);
        m_player = join("Digger");
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private PlayerMock join(String _name)
    {
        PlayerMock player = new Digger(m_server, _name);
        m_server.addPlayer(player);
        player.teleport(new Location(m_world, 8.5, 4, 10.5));
        player.getInventory().setItemInMainHand(new ItemStack(Material.IRON_SHOVEL));
        messages(player);
        return player;
    }

    private Collection<ItemDisplay> crosses()
    {
        return m_world.getEntitiesByClass(ItemDisplay.class);
    }

    private static List<String> messages(PlayerMock _player)
    {
        List<String> texts = new ArrayList<>();
        for (Component text = _player.nextComponentMessage(); text != null; text = _player.nextComponentMessage())
        {
            texts.add(PlainTextComponentSerializer.plainText().serialize(text).replace("prefix", ""));
        }
        return texts;
    }

    private PlayerInteractEvent click(PlayerMock _player, EquipmentSlot _hand)
    {
        PlayerInteractEvent event = new PlayerInteractEvent(_player, Action.RIGHT_CLICK_BLOCK,
                _player.getInventory().getItem(_hand), m_ground, BlockFace.UP, _hand);
        m_server.getPluginManager().callEvent(event);
        return event;
    }

    private void pass(long _ticks)
    {
        m_server.getScheduler().performTicks(_ticks);
    }

    private long drops()
    {
        return m_world.getEntitiesByClass(Item.class).size();
    }

    private void assertNothingDug()
    {
        pass(DIGGING_TICKS + Digging.PERIOD_TICKS);
        assertTrue(m_stashes.contains(m_place));
        assertEquals(0, drops());
        assertEquals(List.of(), m_dug);
    }

    @Test
    void givesTheFindAfterTheDigging()
    {
        click(m_player, EquipmentSlot.HAND);
        pass(DIGGING_TICKS - Digging.PERIOD_TICKS);
        assertTrue(m_stashes.contains(m_place));

        pass(2 * Digging.PERIOD_TICKS);

        assertEquals(Set.of(), m_stashes.all());
        assertEquals(1, drops());
        assertEquals(List.of("Digger marble"), m_dug);
        assertEquals(List.of("Digger 30.0"), m_noises);
        assertEquals(0, crosses().size());
        assertEquals(WEAR, ((Damageable) m_player.getInventory().getItemInMainHand().getItemMeta()).getDamage());
    }

    @Test
    void anOldStashHidesSomethingBetter()
    {
        m_stored.pass(MemoryStashes.OLD_AGE);

        click(m_player, EquipmentSlot.HAND);
        pass(DIGGING_TICKS + Digging.PERIOD_TICKS);

        assertEquals(List.of("Digger treasure"), m_dug);
    }

    @Test
    void theShovelBreaksAtItsLastUse()
    {
        ItemStack worn = new ItemStack(Material.IRON_SHOVEL);
        worn.editMeta(Damageable.class, meta -> meta.setDamage(WEAR * (USES - 1)));
        m_player.getInventory().setItemInMainHand(worn);

        click(m_player, EquipmentSlot.HAND);
        pass(DIGGING_TICKS + Digging.PERIOD_TICKS);

        assertEquals(1, drops());
        assertTrue(m_player.getInventory().getItemInMainHand().isEmpty());
    }

    @Test
    void aStepStopsTheDigging()
    {
        click(m_player, EquipmentSlot.HAND);
        pass(DIGGING_TICKS / 2);
        m_player.teleport(m_player.getLocation().add(1, 0, 0));

        assertNothingDug();
        assertEquals(List.of("stash.interrupted"), messages(m_player));
    }

    @Test
    void anotherItemInHandStopsTheDigging()
    {
        click(m_player, EquipmentSlot.HAND);
        pass(DIGGING_TICKS / 2);
        m_player.getInventory().setItemInMainHand(new ItemStack(Material.BONE));

        assertNothingDug();
        assertEquals(List.of("stash.interrupted"), messages(m_player));
    }

    @Test
    void aDepartureStopsTheDigging()
    {
        click(m_player, EquipmentSlot.HAND);
        pass(DIGGING_TICKS / 2);
        m_player.disconnect();

        assertNothingDug();
    }

    @Test
    void asksForTheShovel()
    {
        m_player.getInventory().setItemInMainHand(new ItemStack(Material.WOODEN_SHOVEL));

        click(m_player, EquipmentSlot.HAND);

        assertNothingDug();
        assertEquals(List.of("stash.shovel-needed"), messages(m_player));
    }

    @Test
    void aStashHasOneDigger()
    {
        PlayerMock other = join("Other");

        click(m_player, EquipmentSlot.HAND);
        click(other, EquipmentSlot.HAND);
        pass(DIGGING_TICKS + Digging.PERIOD_TICKS);

        assertEquals(List.of("stash.busy"), messages(other));
        assertEquals(List.of("Digger marble"), m_dug);
    }

    @Test
    void canStartAgainAfterAnInterruption()
    {
        click(m_player, EquipmentSlot.HAND);
        pass(DIGGING_TICKS / 2);
        m_player.teleport(m_player.getLocation().add(1, 0, 0));
        pass(Digging.PERIOD_TICKS);

        click(m_player, EquipmentSlot.HAND);
        pass(DIGGING_TICKS + Digging.PERIOD_TICKS);

        assertEquals(List.of("Digger marble"), m_dug);
    }

    @Test
    void theShovelNeverMakesAPath()
    {
        m_stashes.remove(m_place);
        m_player.getInventory().setItemInOffHand(new ItemStack(Material.IRON_SHOVEL));

        assertEquals(Event.Result.DENY, click(m_player, EquipmentSlot.HAND).useItemInHand());
        assertEquals(Event.Result.DENY, click(m_player, EquipmentSlot.OFF_HAND).useItemInHand());
    }

    @Test
    void theCrossIsShownOnceAndNeverSaved()
    {
        m_marks.refresh();

        assertEquals(1, crosses().size());
        ItemDisplay cross = crosses().iterator().next();
        assertEquals(false, cross.isPersistent());
        assertEquals(1, cross.getItemStack().getItemMeta().getCustomModelData());

        cross.remove();
        m_marks.refresh();
        assertEquals(1, crosses().size());

        m_marks.clear();
        assertEquals(0, crosses().size());
    }

    private final class DugRecorder implements Listener
    {
        @EventHandler
        public void onStashDug(StashDugEvent _event)
        {
            m_dug.add(_event.getPlayer().getName() + " " + _event.getFind());
        }
    }

    /**
     * A player with what MockBukkit does not have.
     */
    private static final class Digger extends PlayerMock
    {
        Digger(ServerMock _server, String _name)
        {
            super(_server, _name);
        }

        @Override
        public boolean isConnected()
        {
            return isOnline();
        }

        @Override
        public void damageItemStack(EquipmentSlot _slot, int _amount)
        {
            ItemStack item = getInventory().getItem(_slot);
            item.editMeta(Damageable.class, meta -> meta.setDamage(meta.getDamage() + _amount));
            boolean isBroken = ((Damageable) item.getItemMeta()).getDamage() >= item.getType().getMaxDurability();
            getInventory().setItem(_slot, isBroken ? null : item);
        }
    }
}
