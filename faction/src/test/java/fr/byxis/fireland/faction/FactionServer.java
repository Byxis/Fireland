package fr.byxis.fireland.faction;

import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.economy.EconomyServer;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * Give the tests a server with the services of this module and the shipped file. This class contains no test.
 */
public final class FactionServer implements AutoCloseable
{
    private static final int LEVEL = 10;

    private final EconomyServer m_economy = new EconomyServer();
    private final Map<UUID, Integer> m_levels = new HashMap<>();
    private final MovingClock m_clock = new MovingClock();
    private final FactionRules m_rules;
    private final FactionRepository m_repository;
    private final Factions m_factions;
    private final Memberships m_memberships;
    private final Treasury m_treasury;
    private final FactionTexts m_texts;
    private final FactionActions m_actions;
    private Runnable m_question;
    private Runnable m_refusal;

    /**
     * Start the server.
     *
     * @param _folder where the file is created
     * @throws SQLException if the database cannot be created
     */
    public FactionServer(Path _folder) throws SQLException
    {
        FactionSchema.migrate(new MigrationRunner(m_economy.database().get(), EconomyServer.logger()));
        this.m_rules = FactionRules.load(_folder, getClass().getClassLoader());
        this.m_repository = new FactionRepository(m_economy.database().get());
        this.m_factions = reload();
        this.m_memberships = new Memberships(m_factions, m_rules, m_economy.wallet(),
                this::levelOf, m_economy.events(), m_clock);
        this.m_treasury = new Treasury(m_factions, m_rules, m_economy.wallet(), m_economy.events());
        this.m_texts = new FactionTexts(m_economy.messages(), m_economy.players());
        this.m_actions = new FactionActions(m_factions, m_memberships, m_treasury, m_rules, m_texts,
                confirmation());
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
     * Get the shipped rules.
     *
     * @return the rules
     */
    public FactionRules rules()
    {
        return m_rules;
    }

    /**
     * Get the factions.
     *
     * @return the service
     */
    public Factions factions()
    {
        return m_factions;
    }

    /**
     * Get who creates and joins the factions.
     *
     * @return the service
     */
    public Memberships memberships()
    {
        return m_memberships;
    }

    /**
     * Get the money of the factions.
     *
     * @return the service
     */
    public Treasury treasury()
    {
        return m_treasury;
    }

    /**
     * Get what the players can do.
     *
     * @return the actions
     */
    public FactionActions actions()
    {
        return m_actions;
    }

    /**
     * Get the texts.
     *
     * @return the texts
     */
    public FactionTexts texts()
    {
        return m_texts;
    }

    /**
     * Get what keeps the last question, for {@link #accept()}.
     *
     * @return the confirmation
     */
    public Confirmation confirmation()
    {
        return (player, question, warning, action, refusal) ->
        {
            m_question = action;
            m_refusal = refusal;
        };
    }

    /**
     * Get the clock that {@link #wait(Duration)} moves.
     *
     * @return the clock
     */
    public Clock clock()
    {
        return m_clock;
    }

    /**
     * Tell whether a player has to confirm something.
     *
     * @return true if a question waits for its answer
     */
    public boolean isAsking()
    {
        return m_question != null;
    }

    /**
     * Accept the last question.
     */
    public void accept()
    {
        Runnable action = m_question;
        m_question = null;
        action.run();
    }

    /**
     * Refuse the last question.
     */
    public void refuse()
    {
        m_question = null;
        m_refusal.run();
    }

    /**
     * Read the factions again from the database, as a server that starts.
     *
     * @return what was saved
     */
    public Factions reload()
    {
        Factions factions = new Factions(m_repository, m_economy.background(), EconomyServer.logger());
        factions.load();
        return factions;
    }

    /**
     * Connect a player who can pay anything.
     *
     * @param _name the name
     * @return the player
     */
    public PlayerMock join(String _name)
    {
        PlayerMock player = m_economy.join(_name);
        m_economy.wallet().set(player, "1000000");
        return player;
    }

    /**
     * Change the level of a player, which is high enough at first.
     *
     * @param _player the player
     * @param _level  the level
     */
    public void setLevel(PlayerMock _player, int _level)
    {
        m_levels.put(_player.getUniqueId(), _level);
    }

    /**
     * Get the level of a player.
     *
     * @param _player the player
     * @return the level
     */
    public int levelOf(Player _player)
    {
        return m_levels.getOrDefault(_player.getUniqueId(), LEVEL);
    }

    /**
     * Create a faction.
     *
     * @param _leader  who creates it
     * @param _name    its name
     * @param _members who joins it
     */
    public void found(PlayerMock _leader, String _name, PlayerMock... _members)
    {
        m_memberships.create(_leader, _name).ifPresent(FactionServer::fail);
        for (PlayerMock member : _members)
        {
            m_memberships.add(member.getUniqueId(), factionOf(_leader)).ifPresent(FactionServer::fail);
        }
    }

    /**
     * Change a faction without any rule.
     *
     * @param _member a member
     * @param _level  the new level
     * @param _money  the new money of the treasury
     * @param _perks  what is added to the bought perks
     */
    public void set(PlayerMock _member, int _level, int _money, Perk... _perks)
    {
        Faction faction = factionOf(_member).withLevel(_level).withMoney(_money);
        for (Perk perk : _perks)
        {
            faction = faction.withPerk(perk);
        }
        m_factions.put(faction);
    }

    /**
     * Get the faction of a player.
     *
     * @param _player the player
     * @return the faction
     */
    public Faction factionOf(PlayerMock _player)
    {
        return m_factions.factionOf(_player.getUniqueId()).orElseThrow();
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

    /**
     * Let the time pass.
     *
     * @param _duration how long
     */
    public void wait(Duration _duration)
    {
        m_clock.m_now = m_clock.m_now.plus(_duration);
    }

    @Override
    public void close()
    {
        m_economy.close();
    }

    private static void fail(Refusal _refusal)
    {
        throw new AssertionError(_refusal);
    }

    private static final class MovingClock extends Clock
    {
        private Instant m_now = Instant.parse("2026-12-23T12:00:00Z");

        @Override
        public ZoneId getZone()
        {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId _zone)
        {
            return this;
        }

        @Override
        public Instant instant()
        {
            return m_now;
        }
    }
}
