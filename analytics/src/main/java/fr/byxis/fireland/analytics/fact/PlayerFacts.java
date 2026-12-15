package fr.byxis.fireland.analytics.fact;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Record what happens to the players. This is what the other modules use.
 */
public class PlayerFacts
{
    /** The player of the facts about the whole server, which is no real player. */
    public static final UUID SERVER = new UUID(0, 0);

    private final FactRecorder m_recorder;
    private final Clock m_clock;
    private final String m_serverVersion;

    /**
     * Create the entry point.
     *
     * @param _recorder      keeps the facts
     * @param _clock         gives their date
     * @param _serverVersion the version of the plugin, written on each fact to compare two versions
     */
    public PlayerFacts(FactRecorder _recorder, Clock _clock, String _serverVersion)
    {
        this.m_recorder = _recorder;
        this.m_clock = _clock;
        this.m_serverVersion = _serverVersion;
    }

    /**
     * Record a fact without amount, at the place of the player.
     *
     * @param _type    the kind of fact
     * @param _player  who it happens to
     * @param _subject what it is about, or null
     */
    public void record(FactType _type, Player _player, @Nullable String _subject)
    {
        record(_type, _player, _subject, null);
    }

    /**
     * Record a fact at the place of the player.
     *
     * @param _type    the kind of fact
     * @param _player  who it happens to
     * @param _subject what it is about, or null
     * @param _amount  a quantity, for example a price, or null
     */
    public void record(FactType _type, Player _player, @Nullable String _subject, @Nullable BigDecimal _amount)
    {
        record(_type, _player.getUniqueId(), FactPosition.of(_player.getLocation()), _subject, _amount);
    }

    /**
     * Record a fact at a given place. The player can be disconnected.
     *
     * @param _type     the kind of fact
     * @param _player   who it happened to
     * @param _position where it happened
     * @param _subject  what it is about, or null
     * @param _amount   a quantity, for example a price, or null
     */
    public void record(FactType _type, UUID _player, FactPosition _position, @Nullable String _subject,
                       @Nullable BigDecimal _amount)
    {
        m_recorder.record(new Fact(_type.name(), _subject, _amount, _player, _position, m_clock.instant(), m_serverVersion));
    }
}
