package fr.byxis.fireland.economy.booster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.PaymentResult;
import fr.byxis.fireland.economy.token.Purchase;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BoostersTest
{
    private static final Instant START = Instant.parse("2026-12-13T12:00:00Z");
    private static final BoosterLevel ONE = new BoosterLevel(1);
    private static final BoosterLevel TWO = new BoosterLevel(2);

    private final List<String> m_failures = new ArrayList<>();
    private Instant m_now = START;
    private EconomyServer m_server;
    private UUID m_anna;
    private UUID m_ben;
    private Boosters m_boosters;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_anna = m_server.join("Anna").getUniqueId();
        m_ben = m_server.join("Ben").getUniqueId();
        m_boosters = restart();
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private Boosters restart()
    {
        Boosters boosters = new Boosters(new BoosterRepository(m_server.database().get()), m_server.background(),
                m_server.tokens(), m_server.events(), () -> m_now, EconomyServer.logger());
        boosters.load();
        return boosters;
    }

    private void add(UUID _buyer, BoosterLevel _level, int _hours)
    {
        m_boosters.add(_buyer, _level, _hours, null, booster ->
        {
        }, () -> m_failures.add("failed"));
    }

    private void buy(UUID _buyer, BoosterLevel _level, int _hours)
    {
        int price = _level.price(_hours);
        m_server.tokens().give(_buyer, price, Reason.QUEST, "");
        m_server.tokens().pay(_buyer, Purchase.of(price, Reason.BOOSTER, ""), result ->
                m_boosters.add(_buyer, _level, _hours,
                        new Booster.Payment(price, ((PaymentResult.Paid) result).invoice().number()), booster ->
                        {
                        }, () -> m_failures.add("failed")));
    }

    private void wait(int _hours)
    {
        m_now = m_now.plus(Duration.ofHours(_hours));
        m_boosters.tick();
    }

    private String describe(Booster _booster)
    {
        return (_booster.buyer().equals(m_anna) ? "Anna" : "Ben") + _booster.level().number() + "x" + _booster.hours();
    }

    private String active()
    {
        return m_boosters.active().map(this::describe).orElse("none");
    }

    private List<String> waiting()
    {
        return m_boosters.waiting().stream().map(this::describe).toList();
    }

    private List<String> events()
    {
        return m_server.events().events().stream().filter(BoosterEvent.class::isInstance).map(BoosterEvent.class::cast)
                .map(event -> event.getClass().getSimpleName() + " " + describe(event.getBooster())).toList();
    }

    @Test
    void startsTheFirstBoosterAndEndsItOnTime()
    {
        add(m_anna, TWO, 3);
        assertEquals("Anna2x3", active());
        assertEquals(START.plus(Duration.ofHours(3)), m_boosters.active().orElseThrow().endsAt());
        assertEquals(50, m_boosters.experiencePercent());

        wait(2);
        assertEquals("Anna2x3", active());
        wait(1);
        assertEquals("none", active());
        assertEquals(0, m_boosters.experiencePercent());
        assertEquals(List.of("BoosterStartedEvent Anna2x3", "BoosterEndedEvent Anna2x3"), events());
    }

    @Test
    void makesTheOthersWaitInOrder()
    {
        add(m_anna, ONE, 1);
        add(m_ben, ONE, 1);
        add(m_anna, TWO, 1);
        assertEquals(List.of("Ben1x1", "Anna2x1"), waiting());
        wait(1);
        assertEquals("Ben1x1", active());
        wait(1);
        assertEquals("Anna2x1", active());
        wait(1);
        assertEquals("none", active());
    }

    @Test
    void extendsTheBoosterOfTheSamePlayerAndLevel()
    {
        add(m_anna, ONE, 1);
        add(m_ben, ONE, 1);
        add(m_anna, ONE, 3);
        add(m_ben, ONE, 5);
        add(m_anna, ONE, 5);
        List<String> line = List.of("Anna1x3", "Anna1x5", "Ben1x1", "Ben1x5");
        assertEquals(line, waiting());
        m_boosters = restart();
        assertEquals("Anna1x1", active());
        assertEquals(line, waiting());
    }

    @Test
    void keepsTheLineAfterARestart()
    {
        add(m_anna, ONE, 1);
        add(m_ben, TWO, 1);
        m_now = START.plus(Duration.ofMinutes(30));
        m_boosters = restart();
        m_boosters.tick();
        assertEquals("Anna1x1", active());

        m_now = START.plus(Duration.ofHours(10));
        m_boosters = restart();
        m_boosters.tick();
        assertEquals("Ben2x1", active());
        assertEquals(START.plus(Duration.ofHours(11)), m_boosters.active().orElseThrow().endsAt());
    }

    @Test
    void givesTheTokensBackOnlyBeforeTheStart()
    {
        buy(m_ben, ONE, 1);
        buy(m_anna, ONE, 3);
        long started = m_boosters.active().orElseThrow().id();
        long waiting = m_boosters.waiting().getFirst().id();

        assertFalse(m_boosters.cancel(m_ben, started));
        assertFalse(m_boosters.cancel(m_ben, waiting));
        assertTrue(m_boosters.cancel(m_anna, waiting));
        assertFalse(m_boosters.cancel(m_anna, waiting));
        assertEquals(Optional.of(300), m_server.tokens().balance(m_anna));
        assertEquals(Optional.of(0), m_server.tokens().balance(m_ben));
        m_boosters = restart();
        assertEquals(List.of(), waiting());
    }

    @Test
    void givesNothingBackForAFreeBooster()
    {
        add(m_ben, ONE, 1);
        add(m_anna, ONE, 3);
        assertTrue(m_boosters.cancel(m_anna, m_boosters.waiting().getFirst().id()));
        assertEquals(Optional.of(0), m_server.tokens().balance(m_anna));
    }

    @Test
    void stopsTheActiveBooster()
    {
        assertFalse(m_boosters.stop());
        add(m_ben, ONE, 1);
        add(m_anna, ONE, 3);
        assertTrue(m_boosters.stop());
        assertEquals("Anna1x3", active());
    }

    @Test
    void givesTheTokensBackWhenTheBoosterCannotBeStored() throws SQLException
    {
        m_server.database().hide("economy_boosters");
        buy(m_anna, ONE, 1);
        assertEquals(List.of("failed"), m_failures);
        assertEquals("none", active());
        assertEquals(Optional.of(100), m_server.tokens().balance(m_anna));
    }

    @Test
    void givesTheTokensBackAfterACrashBetweenThePaymentAndTheBooster()
    {
        m_server.tokens().give(m_anna, 100, Reason.QUEST, "");
        m_server.tokens().pay(m_anna, Purchase.of(100, Reason.BOOSTER, ""), result ->
        {
        });
        assertEquals(Optional.of(0), m_server.tokens().balance(m_anna));

        restart();
        assertEquals(Optional.of(100), m_server.tokens().balance(m_anna));
        restart();
        assertEquals(Optional.of(100), m_server.tokens().balance(m_anna));
    }

    @Test
    void givesNothingBackForADeliveredBoosterAfterARestart()
    {
        buy(m_anna, ONE, 1);
        buy(m_ben, ONE, 1);
        assertTrue(m_boosters.cancel(m_ben, m_boosters.waiting().getFirst().id()));
        wait(1);

        m_boosters = restart();
        assertEquals(Optional.of(0), m_server.tokens().balance(m_anna));
        assertEquals(Optional.of(100), m_server.tokens().balance(m_ben));
    }

    @Test
    void givesTheTokensBackOnlyOnceTheCancellationIsStored() throws SQLException
    {
        buy(m_ben, ONE, 1);
        buy(m_anna, ONE, 3);
        m_server.database().hide("economy_boosters");
        assertTrue(m_boosters.cancel(m_anna, m_boosters.waiting().getFirst().id()));
        assertEquals(Optional.of(0), m_server.tokens().balance(m_anna));

        m_server.database().show("economy_boosters");
        m_boosters.retrySaves();
        assertEquals(Optional.of(300), m_server.tokens().balance(m_anna));
    }

    @Test
    void savesTheEndLaterWhenTheDatabaseIsDown() throws SQLException
    {
        add(m_anna, ONE, 1);
        m_server.database().hide("economy_boosters");
        wait(1);
        assertEquals("none", active());
        assertEquals(1, m_boosters.countUnsaved());
        m_server.database().show("economy_boosters");
        m_boosters.retrySaves();
        m_boosters = restart();
        assertEquals("none", active());
    }
}
