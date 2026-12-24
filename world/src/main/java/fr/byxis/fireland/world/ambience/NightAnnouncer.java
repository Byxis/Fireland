package fr.byxis.fireland.world.ambience;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.world.WorldMessage;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Announce the nightfall, the blood moon and the sunrise. Run it on the main thread.
 */
public class NightAnnouncer
{
    /** How often the sky is checked. */
    public static final long PERIOD_TICKS = 40;

    private static final Title.Times TIMES = Title.Times.times(Duration.ofSeconds(1), Duration.ofSeconds(5),
            Duration.ofSeconds(1));

    private final Set<String> m_worlds;
    private final Messages m_messages;
    private @Nullable Sky m_last;

    /**
     * Create the announcer.
     *
     * @param _worlds   the names of the worlds where the players are told
     * @param _messages the texts
     */
    public NightAnnouncer(Set<String> _worlds, Messages _messages)
    {
        this.m_worlds = Set.copyOf(_worlds);
        this.m_messages = _messages;
    }

    /**
     * Tell the players if the night starts or ends. The first call announces nothing, because the server just started.
     *
     * @param _sky     the sky now
     * @param _players the connected players
     */
    public void run(Sky _sky, Collection<? extends Player> _players)
    {
        boolean isChanged = m_last != null && m_last.isNight() != _sky.isNight();
        m_last = _sky;
        if (isChanged)
        {
            _players.stream()
                    .filter(player -> m_worlds.contains(player.getWorld().getName()))
                    .forEach(player -> announce(player, _sky));
        }
    }

    private void announce(Player _player, Sky _sky)
    {
        _player.showTitle(Title.title(Component.empty(), m_messages.text(_player, textOf(_sky)), TIMES));
        soundsOf(_sky).forEach(sound -> _player.playSound(_player.getLocation(), sound, SoundCategory.WEATHER, 1, 1));
    }

    private static MessageKey textOf(Sky _sky)
    {
        return switch (_sky)
        {
            case DAY -> WorldMessage.SUNRISE;
            case NIGHT -> WorldMessage.NIGHTFALL;
            case BLOOD_MOON -> WorldMessage.BLOOD_MOON;
        };
    }

    private static List<String> soundsOf(Sky _sky)
    {
        return switch (_sky)
        {
            case DAY -> List.of("gun.hud.night_passed");
            case NIGHT -> List.of("gun.hud.inception");
            case BLOOD_MOON -> List.of("gun.hud.bloodmoon", "gun.hud.cryofunheard");
        };
    }
}
