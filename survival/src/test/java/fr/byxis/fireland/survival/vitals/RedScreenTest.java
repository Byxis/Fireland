package fr.byxis.fireland.survival.vitals;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.Location;
import org.bukkit.WorldBorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class RedScreenTest
{
    private WorldMock m_world;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        m_world = server.addSimpleWorld("map");
        WorldBorder border = m_world.getWorldBorder();
        border.setCenter(100, 0);
        border.setSize(2000);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @ParameterizedTest
    @CsvSource({"100, 0, 1000", "600, 0, 500", "100, -900, 100", "-800, 700, 100", "5000, 0, 1"})
    void measuresTheDistanceToTheNearestSide(double _x, double _z, double _expected)
    {
        assertEquals(_expected, RedScreen.distanceToBorder(new Location(m_world, _x, 64, _z)));
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "-1, 0", "0.5, 2000", "0.75, 4000", "1, 2147483647"})
    void asksForTheDistanceThatGivesTheRedness(double _redness, int _expected)
    {
        assertEquals(_expected, RedScreen.warningDistance(1000, _redness));
    }

    @Test
    void staysRedAtTheMaximumBesideTheBorder()
    {
        assertEquals(Integer.MAX_VALUE, RedScreen.warningDistance(1, 1));
    }
}
