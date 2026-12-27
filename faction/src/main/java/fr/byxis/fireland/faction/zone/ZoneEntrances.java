package fr.byxis.fireland.faction.zone;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.FactionTexts;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Tells a player that they come close to a zone or go away from it, and that their level is too low to capture it. Each of
 * these is told at most once a minute to a player for a zone, so that walking along a border stays quiet.
 */
class ZoneEntrances implements ZoneView
{
    private static final Sound ENTER = sound("gun.hud.enter_area");
    private static final Sound LEAVE = sound("gun.hud.leaving_area");
    private static final Duration QUIET = Duration.ofMinutes(1);

    private final Messages m_messages;
    private final int m_level;
    private final Map<String, Set<Player>> m_near = new HashMap<>();
    private final Map<String, Set<Player>> m_beginners = new HashMap<>();
    private final Map<Notice, Instant> m_told = new HashMap<>();
    private final Clock m_clock;

    /**
     * Create the texts.
     *
     * @param _messages the texts
     * @param _level    the level that a player needs to capture
     * @param _clock    the current date
     */
    ZoneEntrances(Messages _messages, int _level, Clock _clock)
    {
        this.m_messages = _messages;
        this.m_level = _level;
        this.m_clock = _clock;
    }

    @Override
    public void show(ZoneState _state)
    {
        Zone zone = _state.zone();
        Set<Player> near = Set.copyOf(_state.presence().near());
        Set<Player> before = remember(m_near, zone, near);
        forEachNew(near, before, player -> tell(player, zone, Kind.ENTER, () ->
        {
            player.sendActionBar(enterText(_state, player));
            player.playSound(ENTER);
        }));
        forEachNew(before, near, player -> tell(player, zone, Kind.LEAVE, () ->
        {
            player.sendActionBar(m_messages.text(player, ZoneMessage.LEAVE, ZoneMessage.zone(zone)));
            player.playSound(LEAVE);
        }));
        Set<Player> beginners = _state.isActive() ? Set.copyOf(_state.presence().beginners()) : Set.of();
        forEachNew(beginners, remember(m_beginners, zone, beginners), player -> tell(player, zone, Kind.LEVEL,
                () -> m_messages.error(player, ZoneMessage.LEVEL_TOO_LOW, number("level", m_level))));
    }

    @Override
    public void remove(Zone _zone)
    {
        m_near.remove(_zone.id());
        m_beginners.remove(_zone.id());
    }

    private void tell(Player _player, Zone _zone, Kind _kind, Runnable _message)
    {
        Notice notice = new Notice(_player.getUniqueId(), _zone.id(), _kind);
        Instant now = m_clock.instant();
        Instant last = m_told.get(notice);
        if (last == null || !now.isBefore(last.plus(QUIET)))
        {
            m_told.put(notice, now);
            _message.run();
        }
    }

    private Component enterText(ZoneState _state, Player _player)
    {
        return _state.owner().map(faction -> m_messages.text(_player, ZoneMessage.ENTER_OWNED,
                ZoneMessage.zone(_state.zone()), FactionTexts.faction(faction)))
                .orElseGet(() -> m_messages.text(_player, ZoneMessage.ENTER_FREE, ZoneMessage.zone(_state.zone())));
    }

    private static Set<Player> remember(Map<String, Set<Player>> _memory, Zone _zone, Set<Player> _players)
    {
        Set<Player> before = _memory.put(_zone.id(), _players);
        return before == null ? Set.of() : before;
    }

    private static void forEachNew(Set<Player> _players, Set<Player> _before, Consumer<Player> _action)
    {
        _players.stream().filter(player -> !_before.contains(player)).forEach(_action);
    }

    private static Sound sound(String _name)
    {
        return Sound.sound(Key.key(_name), Sound.Source.AMBIENT, 1, 1);
    }

    private enum Kind
    {
        ENTER,
        LEAVE,
        LEVEL
    }

    private record Notice(UUID player, String zone, Kind kind)
    {
    }
}
