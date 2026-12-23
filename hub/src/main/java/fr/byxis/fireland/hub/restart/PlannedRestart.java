package fr.byxis.fireland.hub.restart;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerKickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The restart that the staff planned: its announcements, its bar, then the restart itself. Use it on the main thread.
 */
public class PlannedRestart
{
    private final Server m_server;
    private final Runnable m_restart;
    private final Messages m_messages;
    private final RestartSettings m_settings;
    private final InstantSource m_clock;
    private final Map<Player, BossBar> m_bars = new HashMap<>();
    private @Nullable Countdown m_countdown;
    private Instant m_lastCheck = Instant.EPOCH;

    /**
     * Create the restart. Nothing is planned yet.
     *
     * @param _server   the server
     * @param _restart  restarts the server
     * @param _messages the texts
     * @param _settings when to announce the restart
     * @param _clock    the current time
     */
    public PlannedRestart(Server _server, Runnable _restart, Messages _messages, RestartSettings _settings,
                          InstantSource _clock)
    {
        this.m_server = _server;
        this.m_restart = _restart;
        this.m_messages = _messages;
        this.m_settings = _settings;
        this.m_clock = _clock;
    }

    /**
     * Plan a restart, which replaces the one already planned, and announce it.
     *
     * @param _delay the time before the restart
     */
    public void plan(Duration _delay)
    {
        Instant now = m_clock.instant();
        m_countdown = new Countdown(now, now.plus(_delay));
        m_lastCheck = now;
        announce(_delay);
        showBars(m_countdown, now);
    }

    /**
     * Cancel the planned restart and announce it.
     *
     * @return false if no restart was planned
     */
    public boolean cancel()
    {
        if (m_countdown == null)
        {
            return false;
        }
        m_countdown = null;
        m_bars.forEach(Player::hideBossBar);
        m_bars.clear();
        m_messages.success(m_server, HubMessage.RESTART_CANCELLED);
        return true;
    }

    /**
     * Update the bars, announce the restart when it is time, or restart. Run it once per second.
     */
    public void run()
    {
        if (m_countdown == null)
        {
            return;
        }
        Instant now = m_clock.instant();
        if (m_countdown.isOver(now))
        {
            m_countdown = null;
            restart();
            return;
        }
        m_countdown.findAnnouncement(m_lastCheck, now, m_settings.announcedAt()).ifPresent(this::announce);
        m_lastCheck = now;
        showBars(m_countdown, now);
    }

    private void restart()
    {
        for (Player player : List.copyOf(m_server.getOnlinePlayers()))
        {
            player.kick(m_messages.text(player, HubMessage.RESTART_KICK), PlayerKickEvent.Cause.RESTART_COMMAND);
        }
        m_restart.run();
    }

    private void announce(Duration _remaining)
    {
        m_messages.info(m_server, HubMessage.RESTART_ANNOUNCED, time(_remaining));
    }

    private void showBars(Countdown _countdown, Instant _now)
    {
        m_bars.keySet().retainAll(m_server.getOnlinePlayers());
        float progress = _countdown.progress(_now);
        BossBar.Color color = _countdown.isUrgent(_now) ? BossBar.Color.RED : BossBar.Color.GREEN;
        TagResolver time = time(_countdown.remaining(_now));
        for (Player player : m_server.getOnlinePlayers())
        {
            Component title = m_messages.text(player, HubMessage.RESTART_BAR, time);
            m_bars.computeIfAbsent(player, key -> createBar(key, title)).name(title).progress(progress).color(color);
        }
    }

    private static BossBar createBar(Player _player, Component _title)
    {
        BossBar bar = BossBar.bossBar(_title, 1, BossBar.Color.GREEN, BossBar.Overlay.PROGRESS);
        _player.showBossBar(bar);
        return bar;
    }

    private static TagResolver time(Duration _time)
    {
        return Placeholder.unparsed("time", RemainingTime.format(_time));
    }
}
