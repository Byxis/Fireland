package fr.byxis.fireland.faction.zone;

import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.faction.FactionServer;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Perk;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * Give the tests a server with one zone called harbor, the shipped values, and the services of the zones. It starts at 18:30
 * in Paris, when the captures are open. This class contains no test.
 */
final class ZoneServer implements AutoCloseable
{
    static final String HARBOR = "harbor";
    private static final Duration UNTIL_OPEN = Duration.ofHours(5).plusMinutes(30);
    private static final int HEIGHT = 64;
    private static final int RADIUS = 5;
    private static final int MONEY = 100;

    private final FactionServer m_factions;
    private final World m_world;
    private final ZoneFile m_file;
    private final ZoneRepository m_repository;
    private final Zones m_zones;
    private final ZoneBars m_bars;
    private final ZoneTask m_task;
    private final List<Player> m_rewarded = new ArrayList<>();

    ZoneServer(Path _folder) throws SQLException
    {
        this.m_factions = new FactionServer(_folder);
        this.m_world = economy().get().addSimpleWorld("map");
        this.m_file = ZoneFile.load(_folder, getClass().getClassLoader());
        m_file.create(HARBOR, BlockPlace.of(center()), RADIUS);
        this.m_repository = new ZoneRepository(economy().database().get());
        this.m_zones = new Zones(m_repository, economy().background(), m_factions.factions(), economy().events(),
                EconomyServer.logger());
        this.m_bars = new ZoneBars(messages());
        ZoneSettings settings = m_file.settings();
        this.m_task = new ZoneTask(m_file, m_zones, m_factions.factions(), gains(),
                new ZoneRadar(m_factions.factions(), m_factions::levelOf, settings),
                List.of(m_bars, new ZoneEntrances(messages(), settings.playerLevel(), m_factions.clock()),
                        new CaptureNews(messages()), new ZoneFlag()),
                (player, action) -> m_rewarded.add(player), m_factions.clock());
        m_factions.wait(UNTIL_OPEN);
    }

    FactionServer factions()
    {
        return m_factions;
    }

    EconomyServer economy()
    {
        return m_factions.economy();
    }

    Messages messages()
    {
        return economy().messages();
    }

    ZoneFile file()
    {
        return m_file;
    }

    Zones zones()
    {
        return m_zones;
    }

    ZoneBars bars()
    {
        return m_bars;
    }

    ZoneGains gains()
    {
        return new ZoneGains(m_zones, m_factions.factions(), m_factions.treasury(), economy().tokens(),
                m_factions.texts());
    }

    CommandProvider command()
    {
        return new ZoneCommand(economy().commandSupport(), m_file, m_zones);
    }

    Zone harbor()
    {
        return m_file.find(HARBOR).orElseThrow();
    }

    World world()
    {
        return m_world;
    }

    Location center()
    {
        return new Location(m_world, 0, HEIGHT, 0).toCenterLocation();
    }

    Instant now()
    {
        return m_factions.clock().instant();
    }

    List<Player> rewarded()
    {
        return m_rewarded;
    }

    /**
     * Read the zones again, as a server that starts after a crash.
     *
     * @param _factions the factions that this server read
     * @return what was saved
     */
    Zones reload(Factions _factions)
    {
        Zones zones = new Zones(m_repository, economy().background(), _factions, economy().events(),
                EconomyServer.logger());
        zones.load(m_file);
        return zones;
    }

    /**
     * Connect the leader of a new faction that can capture, far from the zone.
     *
     * @param _player  the name of the leader
     * @param _faction the name of the faction
     * @param _members who joins it
     * @return the leader
     */
    PlayerMock lead(String _player, String _faction, PlayerMock... _members)
    {
        PlayerMock leader = join(_player);
        m_factions.found(leader, _faction, _members);
        m_factions.set(leader, 1, MONEY, Perk.ZONE_CAPTURE);
        return leader;
    }

    PlayerMock join(String _name)
    {
        PlayerMock player = m_factions.join(_name);
        move(player, 1000);
        return player;
    }

    /**
     * Move a player on the line that goes through the center of the zone.
     *
     * @param _player   the player
     * @param _distance the distance to the center, in blocks
     */
    void move(PlayerMock _player, int _distance)
    {
        _player.teleport(center().add(_distance, 0, 0));
    }

    /**
     * Give the zone to the faction of a player, who is the only participant.
     *
     * @param _player the player
     */
    void own(PlayerMock _player)
    {
        m_zones.capture(harbor(), m_factions.factionOf(_player), Set.of(_player.getUniqueId()), now());
    }

    /**
     * Let the zones live for some time, second after second.
     *
     * @param _duration how long
     */
    void play(Duration _duration)
    {
        for (long second = 0; second < _duration.toSeconds(); second++)
        {
            m_factions.wait(Duration.ofSeconds(1));
            m_task.run();
        }
    }

    @Override
    public void close()
    {
        m_factions.close();
    }
}
