package fr.byxis.fireland.progression;

import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.progression.level.ExperienceFile;
import fr.byxis.fireland.progression.level.LevelFile;
import fr.byxis.fireland.progression.level.Levels;
import fr.byxis.fireland.progression.nation.NationRules;
import fr.byxis.fireland.progression.nation.Nations;
import fr.byxis.fireland.progression.player.PlayerProgress;
import fr.byxis.fireland.progression.player.PlayerProgressRepository;
import fr.byxis.fireland.progression.quest.QuestFile;
import fr.byxis.fireland.progression.quest.Quests;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Random;
import org.bukkit.event.Event;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * Give the tests a server with the services of this module and the shipped files. This class contains no test.
 */
public final class ProgressionServer implements AutoCloseable
{
    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    private final EconomyServer m_economy;
    private final SessionStore<PlayerProgress> m_players;
    private final LevelFile m_levelFile;
    private final NationRules m_rules;
    private final QuestFile m_questFile;
    private final Levels m_levels;
    private final Nations m_nations;
    private final Quests m_quests;
    private Instant m_now = Instant.parse("2026-12-14T12:00:00Z");
    private int m_boosterPercent;

    /**
     * Start the server.
     *
     * @param _folder where the files are created
     * @throws SQLException if the database cannot be created
     */
    public ProgressionServer(Path _folder) throws SQLException
    {
        this.m_economy = new EconomyServer();
        ClassLoader resources = getClass().getClassLoader();
        ProgressionSchema.migrate(new MigrationRunner(m_economy.database().get(),
                EconomyServer.logger()));
        this.m_players = m_economy.sessions().add(new PlayerProgressRepository(m_economy.database().get()));
        ExperienceFile experience = ExperienceFile.load(_folder, resources);
        this.m_levelFile = LevelFile.load(_folder, resources, 100, item -> true);
        this.m_rules = NationRules.load(_folder, resources);
        this.m_questFile = QuestFile.load(_folder, resources);
        this.m_levels = new Levels(m_players, experience, m_levelFile, () -> m_boosterPercent, m_economy.events());
        this.m_nations = new Nations(m_players, m_rules, m_economy.events());
        this.m_quests = new Quests(m_players, m_questFile, m_economy.wallet(), m_economy.tokens(), m_levels,
                m_economy.events(), new MovingClock(), new Random(1));
    }

    /**
     * Get the server of the economy.
     *
     * @return the server
     */
    public EconomyServer economy()
    {
        return m_economy;
    }

    /**
     * Get the stored data of the connected players.
     *
     * @return the data
     */
    public SessionStore<PlayerProgress> players()
    {
        return m_players;
    }

    /**
     * Get the data of one connected player.
     *
     * @param _player the player
     * @return the data
     */
    public PlayerProgress progress(PlayerMock _player)
    {
        return m_players.find(_player.getUniqueId()).orElseThrow();
    }

    /**
     * Get the rewards and the shops.
     *
     * @return the file
     */
    public LevelFile levelFile()
    {
        return m_levelFile;
    }

    /**
     * Get the quests of the shipped file.
     *
     * @return the file
     */
    public QuestFile questFile()
    {
        return m_questFile;
    }

    /**
     * Get the levels.
     *
     * @return the service
     */
    public Levels levels()
    {
        return m_levels;
    }

    /**
     * Get the nations.
     *
     * @return the service
     */
    public Nations nations()
    {
        return m_nations;
    }

    /**
     * Get the quests.
     *
     * @return the service
     */
    public Quests quests()
    {
        return m_quests;
    }

    /**
     * Change the hour.
     *
     * @param _now the new hour
     */
    public void moveTo(String _now)
    {
        m_now = Instant.parse(_now);
    }

    /**
     * Get the clock of the server, in Paris.
     *
     * @return the clock
     */
    public Clock clock()
    {
        return new MovingClock();
    }

    /**
     * Change the active booster.
     *
     * @param _percent its bonus
     */
    public void boost(int _percent)
    {
        m_boosterPercent = _percent;
    }

    /**
     * Get the published events of one kind.
     *
     * @param _kind the kind
     * @param <T>   the kind
     * @return the events, from the first to the last
     */
    public <T extends Event> List<T> events(Class<T> _kind)
    {
        return m_economy.events().events().stream().filter(_kind::isInstance).map(_kind::cast).toList();
    }

    @Override
    public void close()
    {
        m_economy.close();
    }

    private final class MovingClock extends Clock
    {
        @Override
        public ZoneId getZone()
        {
            return PARIS;
        }

        @Override
        public Clock withZone(ZoneId _zone)
        {
            return Clock.fixed(m_now, _zone);
        }

        @Override
        public Instant instant()
        {
            return m_now;
        }
    }
}
