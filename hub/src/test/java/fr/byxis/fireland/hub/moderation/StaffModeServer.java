package fr.byxis.fireland.hub.moderation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.HubPermission;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/**
 * A server with the staff mode, for the tests. This class contains no test.
 */
class StaffModeServer implements AutoCloseable
{
    private static final double GROUND = 64;

    private final ServerMock m_server = MockBukkit.mock();
    private final WorldMock m_world = m_server.addSimpleWorld("world");
    private final Plugin m_plugin = MockBukkit.createMockPlugin();
    private final FlatTerrain m_terrain = new FlatTerrain();
    private final List<Player> m_interrupted = new ArrayList<>();
    private final TestTrace m_trace = new TestTrace();
    private final StaffMode m_mode;
    private Optional<Location> m_exit = Optional.empty();

    /**
     * Start the server.
     */
    StaffModeServer()
    {
        m_terrain.setGround(GROUND);
        Interruption interruption = new Interruption(List.of(m_interrupted::add), List.of(player -> m_exit));
        m_mode = new StaffMode(interruption, new ReturnPlaces(m_terrain, player -> respawn()), new ReturnPoints(m_plugin, "staff-mode"),
                new HiddenStaff(m_plugin), m_trace.get(), TestMessages.create(), m_plugin.getLogger());
        m_server.getPluginManager().registerEvents(new StaffModeListener(m_mode, TestMessages.create()), m_plugin);
    }

    /**
     * Connect a player who only plays.
     *
     * @param _name their name
     * @return the player, on the ground and in survival mode
     */
    PlayerMock join(String _name)
    {
        PlayerMock player = m_server.addPlayer(_name);
        player.setGameMode(GameMode.SURVIVAL);
        player.setLocation(new Location(m_world, 10, GROUND, 20, 90, 45));
        CommandRunner.messages(player);
        return player;
    }

    /**
     * Connect a moderator who plays.
     *
     * @param _name their name
     * @return the player
     */
    PlayerMock joinStaff(String _name)
    {
        PlayerMock player = join(_name);
        allow(player, true);
        return player;
    }

    /**
     * Give or remove the permission of the mode.
     *
     * @param _player    the player
     * @param _isAllowed whether they have it
     */
    void allow(Player _player, boolean _isAllowed)
    {
        _player.addAttachment(m_plugin, HubPermission.STAFF_MODE.path(), _isAllowed);
    }

    /**
     * Say that a player is in a nest or in a bunker.
     *
     * @param _exit where its exit leads
     */
    void setExit(Location _exit)
    {
        this.m_exit = Optional.of(_exit);
    }

    /**
     * Check what a player has read since the last check.
     *
     * @param _player   the player
     * @param _messages the keys of the messages, in order
     */
    static void assertReads(PlayerMock _player, String... _messages)
    {
        assertEquals(List.of(_messages), CommandRunner.messages(_player));
    }

    /**
     * Create the list of the watched players.
     *
     * @param _isShown whether the game of a moderator knows the players at once
     * @return the list
     */
    Watches watches(boolean _isShown)
    {
        return new Watches(m_mode, (viewer, target) -> _isShown, m_trace.get(), TestMessages.create());
    }

    TestTrace trace()
    {
        return m_trace;
    }

    Location respawn()
    {
        return new Location(m_world, -50, GROUND, -50);
    }

    ServerMock get()
    {
        return m_server;
    }

    Plugin plugin()
    {
        return m_plugin;
    }

    StaffMode mode()
    {
        return m_mode;
    }

    FlatTerrain terrain()
    {
        return m_terrain;
    }

    List<Player> interrupted()
    {
        return m_interrupted;
    }

    @Override
    public void close()
    {
        MockBukkit.unmock();
    }
}
