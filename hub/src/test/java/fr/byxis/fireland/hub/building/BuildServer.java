package fr.byxis.fireland.hub.building;

import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.moderation.ReturnPlaces;
import fr.byxis.fireland.hub.moderation.ReturnPoints;
import fr.byxis.fireland.hub.moderation.Terrain;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/**
 * A server with the build mode, for the tests. This class contains no test.
 */
public class BuildServer implements AutoCloseable
{
    private static final double GROUND = 64;

    private final ServerMock m_server = MockBukkit.mock();
    private final WorldMock m_map = m_server.addSimpleWorld("world");
    private final WorldMock m_build = m_server.addSimpleWorld("build");
    private final Plugin m_plugin = MockBukkit.createMockPlugin();
    private final Set<Player> m_fighters = new HashSet<>();
    private final BuildSettings m_settings = new BuildSettings("build", "world", Set.of("world"), Set.of("worldedit"),
            Set.of("build", "msg"), 10, 256);
    private final BuildMode m_mode;

    /**
     * Start the server.
     */
    public BuildServer()
    {
        m_mode = new BuildMode(m_settings.world(), List.of(new BuildRefusal(m_fighters::contains, HubMessage.BUILD_COMBAT)),
                new ReturnPlaces(new OpenGround(), player -> respawn()), new ReturnPoints(m_plugin, "build-mode"),
                new ReturnPoints(m_plugin, "build-place"), new InventoryAside(m_plugin), TestMessages.create(),
                m_plugin.getLogger());
        m_server.getPluginManager().registerEvents(new BuildListener(m_mode, new AllowedCommands(m_settings,
                label -> label.startsWith("/") ? Optional.of("WorldEdit") : Optional.empty()), TestMessages.create()),
                m_plugin);
    }

    /**
     * Connect a builder who plays.
     *
     * @param _name their name
     * @return the player, in survival mode on the map
     */
    public PlayerMock join(String _name)
    {
        PlayerMock player = m_server.addPlayer(_name);
        player.setGameMode(GameMode.SURVIVAL);
        player.setLocation(new Location(m_map, 10, GROUND, 20, 90, 45));
        allow(player, true);
        CommandRunner.messages(player);
        return player;
    }

    /**
     * Give or remove the permission of the mode.
     *
     * @param _player    the player
     * @param _isAllowed whether they have it
     */
    public void allow(Player _player, boolean _isAllowed)
    {
        _player.addAttachment(m_plugin, HubPermission.BUILD_USE.path(), _isAllowed);
    }

    /**
     * Put a player in combat.
     *
     * @param _player the player
     */
    public void startFight(Player _player)
    {
        m_fighters.add(_player);
    }

    /**
     * Get where a player without any place comes back.
     *
     * @return where a player without any place comes back
     */
    public Location respawn()
    {
        return new Location(m_map, -50, GROUND, -50);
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
     * Get the real map.
     *
     * @return the real map
     */
    public WorldMock map()
    {
        return m_map;
    }

    /**
     * Get the world of the builders.
     *
     * @return the world of the builders
     */
    public WorldMock buildWorld()
    {
        return m_build;
    }

    /**
     * Get the plugin of the mode.
     *
     * @return the plugin of the mode
     */
    public Plugin plugin()
    {
        return m_plugin;
    }

    /**
     * Get the mode.
     *
     * @return the mode
     */
    public BuildMode mode()
    {
        return m_mode;
    }

    @Override
    public void close()
    {
        MockBukkit.unmock();
    }

    private static final class OpenGround implements Terrain
    {
        @Override
        public Optional<Location> findGround(Location _from)
        {
            return Optional.of(_from);
        }

        @Override
        public boolean isBlocked(Player _player, Location _place)
        {
            return false;
        }
    }
}
