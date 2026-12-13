package fr.byxis.fireland.analytics.fact;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Build facts for the tests. This class contains no test.
 */
public final class Facts
{
    /** The date of the facts, unless a test gives another one. */
    public static final Instant NOW = Instant.parse("2027-03-01T12:00:00Z");
    /** A first player. */
    public static final UUID ANNA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    /** A second player. */
    public static final UUID BORIS = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private Facts()
    {
    }

    /**
     * Create a death.
     *
     * @param _player the victim
     * @param _cause  what killed them
     * @return the fact, recorded now in the world named world
     */
    public static Fact death(UUID _player, String _cause)
    {
        return death(_player, _cause, NOW, "6.0");
    }

    /**
     * Create a death that happened at a given date.
     *
     * @param _player  the victim
     * @param _cause   what killed them
     * @param _date    when they died
     * @param _version the version of the plugin
     * @return the fact, recorded in the world named world
     */
    public static Fact death(UUID _player, String _cause, Instant _date, String _version)
    {
        return new Fact(PlayerFactType.DEATH.name(), _cause, null, _player,
                new FactPosition("world", 10, 64, -20), _date, _version);
    }

    /**
     * Create a fact with an amount, of a type that belongs to another module.
     *
     * @param _player  who bought
     * @param _subject what was bought
     * @param _amount  the price
     * @return the fact, recorded now in the world named world
     */
    public static Fact purchase(UUID _player, String _subject, String _amount)
    {
        return new Fact("ITEM_BOUGHT", _subject, new BigDecimal(_amount), _player,
                new FactPosition("world", 0, 64, 0), NOW, "6.0");
    }
}
