package fr.byxis.fireland.core.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.HashSet;
import java.util.List;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class CommandCaseListenerTest
{
    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        m_player = MockBukkit.mock().addPlayer("Player");
        CommandCase commands = new CommandCase();
        commands.add(LiteralArgumentBuilder.literal("bank").build(), List.of());
        MockBukkit.getMock().getPluginManager().registerEvents(new CommandCaseListener(commands),
                MockBukkit.createMockPlugin());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private String send(String _command, boolean _cancelled)
    {
        PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(m_player, _command, new HashSet<>());
        event.setCancelled(_cancelled);
        event.callEvent();
        return event.getMessage();
    }

    @Test
    void correctsTheCapitalLetters()
    {
        assertEquals("/bank", send("/BANK", false));
        assertEquals("/bank", send("/bank", false));
    }

    @Test
    void leavesACommandThatIsRefused()
    {
        assertEquals("/BANK", send("/BANK", true));
    }

    @Test
    void acceptsASlashAlone()
    {
        assertEquals("/", send("/", false));
    }
}
