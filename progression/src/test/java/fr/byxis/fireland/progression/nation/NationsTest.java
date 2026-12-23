package fr.byxis.fireland.progression.nation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.TokenCashier;
import fr.byxis.fireland.progression.ProgressionServer;
import fr.byxis.fireland.progression.player.PlayerProgress;
import fr.byxis.fireland.progression.player.PlayerProgressRepository;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class NationsTest
{
    @TempDir
    private Path m_folder;

    private ProgressionServer m_server;
    private Nations m_nations;
    private NationShop m_shop;
    private PlayerMock m_player;
    private boolean m_isDelivered;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new ProgressionServer(m_folder);
        EconomyServer economy = m_server.economy();
        m_nations = m_server.nations();
        m_shop = new NationShop(m_nations, economy.wallet(), economy.tokens(),
                new TokenCashier(economy.tokens(), economy.messages()), economy.messages());
        m_player = economy.join("Anna");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void buy(int _tokens, int _money)
    {
        m_nations.choose(m_player, Nation.STATE);
        m_server.economy().tokens().give(m_player.getUniqueId(), _tokens, Reason.QUEST, "");
        m_server.economy().wallet().give(m_player, BigDecimal.valueOf(_money), Reason.QUEST);
        m_shop.buyChoice(m_player, () -> m_isDelivered = true);
    }

    @Test
    void theFirstChoiceIsFreeAndAnnounced()
    {
        assertTrue(m_nations.choose(m_player, Nation.STATE));
        assertFalse(m_nations.choose(m_player, Nation.OUTCASTS));

        assertEquals(Nation.STATE, m_nations.nationOf(m_player));
        List<NationChangedEvent> events = m_server.events(NationChangedEvent.class);
        assertEquals(1, events.size());
        assertEquals(Nation.NEUTRAL, events.getFirst().getPreviousNation());
    }

    @Test
    void theRankIsAnnouncedOnlyWhenItGrows()
    {
        m_nations.choose(m_player, Nation.OUTCASTS);
        for (int i = 0; i < 60; i++)
        {
            m_nations.countKill(m_player, Enemy.PLAYER);
        }

        assertEquals(2, m_nations.rankOf(m_player));
        assertEquals(List.of(1, 2),
                m_server.events(RankReachedEvent.class).stream().map(RankReachedEvent::getRank).toList());
        assertEquals(90, m_nations.priceFor(m_player, Nation.OUTCASTS, 100));
    }

    @Test
    void aChangeCostsTokensAndMoney()
    {
        buy(5, 1000);

        assertTrue(m_isDelivered);
        assertEquals(ChoiceRight.BOUGHT, m_nations.allegianceOf(m_player).right());
        assertEquals(Optional.of(0), m_server.economy().tokens().balance(m_player.getUniqueId()));
        assertEquals(0, m_server.economy().wallet().balance(m_player).signum());
        assertTrue(m_nations.choose(m_player, Nation.OUTCASTS));
    }

    @Test
    void withoutEnoughMoneyTheTokensAreKept()
    {
        buy(5, 999);

        assertFalse(m_isDelivered);
        assertEquals(List.of("progression.nation.not-enough-money"), EconomyServer.read(m_player));
        assertEquals(Optional.of(5), m_server.economy().tokens().balance(m_player.getUniqueId()));
    }

    @Test
    void withoutEnoughTokensTheMoneyIsKept()
    {
        buy(4, 1000);

        assertFalse(m_isDelivered);
        assertEquals(0, new BigDecimal(1000).compareTo(m_server.economy().wallet().balance(m_player)));
        assertEquals(ChoiceRight.NONE, m_nations.allegianceOf(m_player).right());
    }

    private PlayerProgress waitForTheChoice()
    {
        PlayerProgressRepository repository = new PlayerProgressRepository(m_server.economy().database().get());
        return assertTimeoutPreemptively(Duration.ofSeconds(10), () ->
        {
            PlayerProgress stored = repository.load(m_player.getUniqueId());
            while (stored.allegiance().nation() == Nation.NEUTRAL)
            {
                Thread.sleep(10);
                stored = repository.load(m_player.getUniqueId());
            }
            return stored;
        });
    }

    @Test
    void theChoiceIsSavedWithoutWhatWaitsForTheWorld()
    {
        m_server.levels().set(m_player, 12);
        m_server.players().update(m_player.getUniqueId(), progress -> progress.withReward(12));

        m_nations.choose(m_player, Nation.STATE);

        PlayerProgress stored = waitForTheChoice();
        assertEquals(Nation.STATE, stored.allegiance().nation());
        assertEquals(0, stored.level().level());
        assertEquals(Set.of(), stored.rewards());
        assertEquals(12, m_server.progress(m_player).level().level());
    }
}
