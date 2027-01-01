package fr.byxis.fireland.hub.summary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import fr.byxis.fireland.core.message.TestMessages;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class LoginSummaryTest
{
    private final List<Runnable> m_later = new ArrayList<>();
    private PlayerMock m_anna;

    @BeforeEach
    void setUp()
    {
        m_anna = MockBukkit.mock().addPlayer("Anna");
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private List<String> join(Pending _pending)
    {
        LoginSummary summary = new LoginSummary(TestMessages.create(), player -> _pending, m_later::add);
        summary.onJoin(new PlayerJoinEvent(m_anna, Component.empty()));
        m_later.forEach(Runnable::run);
        List<String> messages = new ArrayList<>();
        for (Component message = m_anna.nextComponentMessage(); message != null; message = m_anna.nextComponentMessage())
        {
            String text = PlainTextComponentSerializer.plainText().serialize(message);
            messages.add(text.substring(text.indexOf("summary.")));
        }
        return messages;
    }

    @Test
    void saysEverythingThatWaits()
    {
        assertEquals(List.of("summary.crafts", "summary.quests", "summary.bounty"), join(new Pending(2, 1, false, 500)));
    }

    @Test
    void saysTheBonusInsteadOfTheQuests()
    {
        assertEquals(List.of("summary.bonus"), join(new Pending(0, 0, true, 0)));
    }

    @Test
    void saysNothingWhenNothingWaits()
    {
        assertEquals(List.of(), join(new Pending(0, 0, false, 0)));
    }

    @Test
    void saysNothingToAPlayerWhoLeftBeforeTheSummary()
    {
        LoginSummary summary = new LoginSummary(TestMessages.create(), player -> new Pending(1, 1, false, 1), m_later::add);
        summary.onJoin(new PlayerJoinEvent(m_anna, Component.empty()));
        m_anna.disconnect();

        m_later.forEach(Runnable::run);

        assertNull(m_anna.nextComponentMessage());
    }
}
