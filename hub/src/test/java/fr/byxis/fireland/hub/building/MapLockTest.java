package fr.byxis.fireland.hub.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.CommandRunner;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.map.MapCommand;
import fr.byxis.fireland.hub.map.MapZones;
import fr.byxis.fireland.hub.map.ZoneFiles;
import io.papermc.paper.command.brigadier.Commands;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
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
