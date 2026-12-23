package fr.byxis.fireland.survival.combat;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.survival.SurvivalMessage;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * The bar at the top of the screen that shows the time left in combat.
 */
public class CombatBars
{
    private final Messages m_messages;
    private final Duration m_length;
    private final Map<UUID, BossBar> m_bars = new HashMap<>();

    /**
     * Create the bars.
     *
     * @param _messages the texts
     * @param _length   the time that fills a bar
     */
    public CombatBars(Messages _messages, Duration _length)
    {
        this.m_messages = _messages;
        this.m_length = _length;
    }

    /**
     * Show the time left to a player.
     *
     * @param _player    the player
     * @param _remaining the time left, at most the one that fills a bar
     */
    public void show(Player _player, Duration _remaining)
    {
        BossBar bar = m_bars.computeIfAbsent(_player.getUniqueId(),
                player -> BossBar.bossBar(Component.empty(), 1, BossBar.Color.RED, BossBar.Overlay.PROGRESS));
        long seconds = _remaining.plusSeconds(1).minusNanos(1).toSeconds();
        bar.name(m_messages.text(_player, SurvivalMessage.COMBAT_BAR, Placeholders.number("seconds", seconds)));
        bar.progress((float) _remaining.toMillis() / m_length.toMillis());
        _player.showBossBar(bar);
    }

    /**
     * Remove the bar of a player, if there is one.
     *
     * @param _player the player
     */
    public void hide(Player _player)
    {
        BossBar bar = m_bars.remove(_player.getUniqueId());
        if (bar != null)
        {
            _player.hideBossBar(bar);
        }
    }
}
