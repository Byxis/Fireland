package fr.byxis.fireland.hub.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.map.MapCommand;
import fr.byxis.fireland.hub.map.MapZones;
import fr.byxis.fireland.hub.map.ZoneFiles;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.event.player.PlayerItemFrameChangeEvent;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class MapLockTest
{
    private final List<Player> m_listed = new ArrayList<>();
    @TempDir
    private Path m_folder;
    private BuildServer m_server;
    private MapLock m_lock;
    private PlayerMock m_reviewer;
    private CommandRunner m_commands;

    @BeforeEach
    void setUp()
    {
        m_server = new BuildServer();
        m_lock = createLock();
        m_server.get().getPluginManager().registerEvents(new MapLockListener(m_lock), m_server.plugin());
        m_reviewer = m_server.join("Anna");
        m_reviewer.addAttachment(m_server.plugin(), HubPermission.MAP_PUBLISH.path(), true);
        CommandSupport support = new CommandSupport(TestMessages.create(), null);
        m_commands = new CommandRunner(new MapCommand(support, m_lock, new MapZones(new ZoneFiles(m_folder)), null, null, null),
                new BuildCommand(support, m_server.mode(), null, m_listed::add, Commands.literal("zone")));
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private MapLock createLock()
    {
        return new MapLock(m_server.plugin(), Set.of("world"), TestMessages.create());
    }

    private boolean canBreak(Player _player)
    {
        Block block = _player.getWorld().getBlockAt(1, 64, 1);
        block.setType(Material.STONE);
        BlockBreakEvent event = new BlockBreakEvent(block, _player);
        m_server.get().getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    @Test
    void theMapIsClosedAtFirstAndTheOtherWorldsAreOpen()
    {
        assertTrue(m_lock.isClosed(m_server.map()));
        assertFalse(m_lock.isClosed(m_server.buildWorld()));
    }

    @Test
    void aMaintenanceOpensItUntilItsEndEvenAfterARestart() throws CommandSyntaxException
    {
        assertEquals(List.of("map.opened"), m_commands.run(m_reviewer, "map open"));
        assertEquals(List.of("map.already-open"), m_commands.run(m_reviewer, "map open"));
        assertFalse(m_lock.isClosed("world"));
        assertFalse(createLock().isClosed("world"));

        assertEquals(List.of("map.closed-again"), m_commands.run(m_server.get().getConsoleSender(), "map close"));
        assertEquals(List.of("map.already-closed"), m_commands.run(m_reviewer, "map close"));
        assertTrue(m_lock.isClosed("world"));
        assertTrue(createLock().isClosed("world"));
    }

    @Test
    void aConnectedPlayerKeepsItClosed() throws CommandSyntaxException
    {
        PlayerMock player = m_server.join("Ben");
        m_server.allow(player, false);

        assertEquals(List.of("map.players"), m_commands.run(m_reviewer, "map open"));

        assertTrue(m_lock.isClosed("world"));
    }

    @Test
    void aReviewerWhoConnectsIsReminded()
    {
        m_lock.join(m_reviewer);
        assertEquals(List.of(), CommandRunner.messages(m_reviewer));
        m_lock.open(m_server.get().getConsoleSender());

        m_lock.join(m_reviewer);

        assertEquals(List.of("map.still-open"), CommandRunner.messages(m_reviewer));
    }

    @Test
    void onlyTheCreativeModeIsRefusedByHand()
    {
        assertTrue(canBreak(m_reviewer));

        m_reviewer.setGameMode(GameMode.CREATIVE);
        assertFalse(canBreak(m_reviewer));
        assertEquals(List.of("map.closed"), CommandRunner.messages(m_reviewer));

        m_lock.open(m_server.get().getConsoleSender());
        assertTrue(canBreak(m_reviewer));
    }

    @Test
    void theDecorationIsClosedToo()
    {
        ArmorStand stand = m_server.map().spawn(m_reviewer.getLocation(), ArmorStand.class);
        assertTrue(canHit(m_reviewer, stand));

        m_reviewer.setGameMode(GameMode.CREATIVE);
        assertFalse(canHit(m_reviewer, stand));
        assertEquals(List.of("map.closed"), CommandRunner.messages(m_reviewer));
        assertTrue(canHit(m_reviewer, m_server.map().spawn(m_reviewer.getLocation(), Zombie.class)));

        ItemFrame frame = m_server.map().spawn(m_reviewer.getLocation(), ItemFrame.class);
        PlayerItemFrameChangeEvent change = new PlayerItemFrameChangeEvent(m_reviewer, frame, new ItemStack(Material.STONE),
                PlayerItemFrameChangeEvent.ItemFrameChangeAction.REMOVE);
        m_server.get().getPluginManager().callEvent(change);
        assertTrue(change.isCancelled());

        EntityPlaceEvent place = new EntityPlaceEvent(stand, m_reviewer, m_server.map().getBlockAt(0, 64, 0), BlockFace.UP,
                EquipmentSlot.HAND);
        m_server.get().getPluginManager().callEvent(place);
        assertTrue(place.isCancelled());
    }

    private boolean canHit(Player _player, Entity _entity)
    {
        EntityDamageByEntityEvent event = new EntityDamageByEntityEvent(_player, _entity,
                EntityDamageEvent.DamageCause.ENTITY_ATTACK,
                DamageSource.builder(DamageType.PLAYER_ATTACK).withCausingEntity(_player).withDirectEntity(_player).build(), 1);
        m_server.get().getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    @Test
    void theCommandsNeedTheirPermission() throws CommandSyntaxException
    {
        PlayerMock player = m_server.join("Ben");
        assertThrows(CommandSyntaxException.class, () -> m_commands.run(player, "map open"));
        assertEquals(List.of("build.entered"), m_commands.run(player, "build"));
        assertEquals(List.of(), m_commands.run(player, "build"));
        assertEquals(List.of(player), m_listed);
        assertEquals(List.of("build.left"), m_commands.run(player, "build off"));

        m_server.allow(player, false);
        assertThrows(CommandSyntaxException.class, () -> m_commands.run(player, "build"));
        assertEquals(List.of("command.players-only"), m_commands.run(m_server.get().getConsoleSender(), "build"));
    }
}
