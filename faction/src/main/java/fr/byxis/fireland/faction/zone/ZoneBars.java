package fr.byxis.fireland.faction.zone;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionTexts;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * The bar at the top of the screen of the players around a zone, as long as it can be captured.
 */
class ZoneBars implements ZoneView
{
    private static final float COMPLETE = 100;

    private final Messages m_messages;
    private final Map<String, Map<Player, BossBar>> m_bars = new HashMap<>();

    /**
     * Create the bars.
     *
     * @param _messages the texts
     */
    ZoneBars(Messages _messages)
    {
        this.m_messages = _messages;
    }

    @Override
    public void show(ZoneState _state)
    {
        Map<Player, BossBar> bars = m_bars.computeIfAbsent(_state.zone().id(), id -> new HashMap<>());
        bars.entrySet().removeIf(shown ->
        {
            boolean isGone = !_state.isActive() || !_state.presence().near().contains(shown.getKey());
            if (isGone)
            {
                shown.getKey().hideBossBar(shown.getValue());
            }
            return isGone;
        });
        if (_state.isActive())
        {
            _state.presence().near().forEach(player -> update(_state, player, bars));
        }
    }

    @Override
    public void remove(Zone _zone)
    {
        m_bars.getOrDefault(_zone.id(), Map.of()).forEach(Player::hideBossBar);
        m_bars.remove(_zone.id());
    }

    /**
     * Get what a player reads above the screen.
     *
     * @param _player the player
     * @return the text of each bar, by the name of its zone
     */
    Map<String, Component> textsOf(Player _player)
    {
        return m_bars.entrySet().stream().filter(zone -> zone.getValue().containsKey(_player))
                .collect(Collectors.toMap(Map.Entry::getKey, zone -> zone.getValue().get(_player).name()));
    }

    private void update(ZoneState _state, Player _player, Map<Player, BossBar> _bars)
    {
        Component text = _state.holder().map(faction -> m_messages.text(_player, ZoneMessage.BAR_POINTS,
                ZoneMessage.zone(_state.zone()), FactionTexts.faction(faction), number("points", _state.percent())))
                .orElseGet(() -> m_messages.text(_player, ZoneMessage.BAR_AVAILABLE, ZoneMessage.zone(_state.zone())));
        BossBar.Color color = _state.holder().map(ZoneBars::colorOf).orElse(BossBar.Color.WHITE);
        BossBar bar = _bars.computeIfAbsent(_player, player ->
        {
            BossBar created = BossBar.bossBar(text, 0, color, BossBar.Overlay.NOTCHED_10);
            player.showBossBar(created);
            return created;
        });
        bar.name(text).progress(_state.percent() / COMPLETE).color(color);
    }

    private static BossBar.Color colorOf(Faction _faction)
    {
        return switch (_faction.color())
        {
            case DARK_RED -> BossBar.Color.RED;
            case GOLD, YELLOW -> BossBar.Color.YELLOW;
            case GREEN, DARK_GREEN -> BossBar.Color.GREEN;
            case AQUA, DARK_AQUA, DARK_BLUE -> BossBar.Color.BLUE;
            case DARK_PURPLE -> BossBar.Color.PURPLE;
            case LIGHT_PURPLE -> BossBar.Color.PINK;
            default -> BossBar.Color.WHITE;
        };
    }
}
