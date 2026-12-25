package fr.byxis.fireland.nest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.entry.EntryRules;
import fr.byxis.fireland.nest.file.NestFiles;
import fr.byxis.fireland.nest.file.NestInstaller;
import fr.byxis.fireland.nest.file.NestReader;
import fr.byxis.fireland.nest.file.Nests;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Optional;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class NestStatusesTest
{
    private static final String LABORATORY = "laboratoire";
    private static final int TOKENS = 26;

    @TempDir
    private Path m_folder;
    private NestServer m_server;
    private Nests m_nests;
    private NestStatuses m_statuses;
    private PlayerMock m_anna;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new NestServer();
        NestInstaller installer = new NestInstaller(m_folder, m_folder.resolve("essaim.yml"));
        installer.install();
        m_nests = new Nests(new NestFiles(installer.folder(), new NestReader(item -> true, monster -> true)),
                Logger.getAnonymousLogger());
        m_statuses = new NestStatuses(m_nests, m_server.expeditions(), m_server.rewards(),
                new EntryRules(TestNests.SETTINGS.cooldown()), TestNests.SETTINGS.rewardDelay(), m_server.clock());
        m_anna = m_server.joinInside("Anna");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private NestStatus status(String _nest)
    {
        return m_statuses.of(m_anna.getUniqueId(), _nest).orElseThrow();
    }

    private void win()
    {
        Nest nest = m_nests.find(LABORATORY).orElseThrow();
        m_server.expeditions().start(m_server.open(nest, m_anna), Difficulty.ESCAPE);
        m_server.expeditions().finish(LABORATORY);
        m_server.expeditions().close(LABORATORY);
    }

    @Test
    void aNewPlayerCanEnterAndReceiveTheTokens()
    {
        assertEquals(new NestStatus(NestStatus.Access.FREE, Duration.ZERO, TOKENS, Duration.ZERO), status(LABORATORY));
    }

    @Test
    void aGroupInsideOccupiesTheNest()
    {
        m_server.open(m_nests.find(LABORATORY).orElseThrow(), m_anna);

        assertEquals(NestStatus.Access.OCCUPIED, status(LABORATORY).access());
    }

    @Test
    void aSuccessStartsTheTwoWaits()
    {
        win();

        assertEquals(new NestStatus(NestStatus.Access.WAITING, Duration.ofHours(1), TOKENS, Duration.ofDays(7)),
                status(LABORATORY));

        m_server.clock().advance(Duration.ofHours(1));
        assertEquals(new NestStatus(NestStatus.Access.FREE, Duration.ZERO, TOKENS, Duration.ofDays(7).minusHours(1)),
                status(LABORATORY));

        m_server.clock().advance(Duration.ofDays(7));
        assertEquals(new NestStatus(NestStatus.Access.FREE, Duration.ZERO, TOKENS, Duration.ZERO), status(LABORATORY));
    }

    @Test
    void aSuccessWithoutTokensDoesNotStartTheirWaitAgain()
    {
        win();
        m_server.clock().advance(Duration.ofDays(2));
        win();

        assertEquals(Duration.ofHours(1), status(LABORATORY).entryIn());
        assertEquals(Duration.ofDays(5), status(LABORATORY).tokensIn());
    }

    @Test
    void theStaffCanCloseANest()
    {
        assertEquals(NestStatus.Access.CLOSED, status("crypte").access());
    }

    @Test
    void anUnknownNestHasNoStatus()
    {
        assertEquals(Optional.empty(), m_statuses.of(m_anna.getUniqueId(), "nowhere"));
    }
}
