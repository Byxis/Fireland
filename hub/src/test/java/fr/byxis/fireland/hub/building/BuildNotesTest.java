package fr.byxis.fireland.hub.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.message.TestMessages;
import java.util.List;
import org.bukkit.entity.TextDisplay;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BuildNotesTest
{
    private BuildServer m_server;
    private BuildNotes m_notes;
    private PlayerMock m_builder;

    @BeforeEach
    void setUp()
    {
        m_server = new BuildServer();
        m_notes = new BuildNotes(m_server.plugin(), m_server.mode(), TestMessages.create());
        m_builder = m_server.join("Anna");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    @Test
    void aPlayerOutsideTheModeWritesNothing()
    {
        m_notes.add(m_builder, "a bus");
        m_notes.removeNearest(m_builder);

        assertEquals(List.of("build.outside", "build.outside"), CommandRunner.messages(m_builder));
        assertTrue(m_builder.getWorld().getEntitiesByClass(TextDisplay.class).isEmpty());
    }
}
