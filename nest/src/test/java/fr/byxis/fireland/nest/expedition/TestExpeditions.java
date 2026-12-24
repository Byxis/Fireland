package fr.byxis.fireland.nest.expedition;

import fr.byxis.fireland.nest.TestNests;
import java.time.Instant;
import java.util.UUID;

/**
 * Groups for the tests of the other packages. This class contains no test.
 */
public final class TestExpeditions
{
    private TestExpeditions()
    {
    }

    /**
     * Create a group that has just arrived.
     *
     * @param _nest the identifier of the nest
     * @param _now  the current date
     * @return the group, with its leader
     */
    public static Expedition inTheHall(String _nest, Instant _now)
    {
        return new Expedition(TestNests.nest(_nest), UUID.randomUUID(), TestNests.SETTINGS, _now);
    }
}
