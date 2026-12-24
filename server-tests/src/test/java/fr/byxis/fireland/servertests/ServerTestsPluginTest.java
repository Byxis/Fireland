package fr.byxis.fireland.servertests;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class ServerTestsPluginTest
{
    @BeforeEach
    void startServer()
    {
        MockBukkit.mock();
    }

    @AfterEach
    void stopServer()
    {
        System.clearProperty(ServerTestsPlugin.PROPERTY);
        MockBukkit.unmock();
    }

    @Test
    void staysOffOnAnotherServer()
    {
        assertFalse(MockBukkit.load(ServerTestsPlugin.class).isEnabled());
    }

    @Test
    void startsOnATestServer()
    {
        System.setProperty(ServerTestsPlugin.PROPERTY, "true");

        assertTrue(MockBukkit.load(ServerTestsPlugin.class).isEnabled());
    }
}
