package fr.byxis.fireland.faction.zone;

import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.progression.level.ExperienceAction;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Makes the zones live, once a second: their gains, their captures and what the players see of them.
 */
class ZoneTask implements Runnable
{
    private final ZoneFile m_file;
    private final Zones m_zones;
    private final Factions m_factions;
    private final ZoneGains m_gains;
    private final ZoneRadar m_radar;
    private final List<ZoneView> m_views;
    private final BiConsumer<Player, ExperienceAction> m_experience;
    private final Clock m_clock;
    private final Map<String, Capture> m_captures = new HashMap<>();
    private final Map<String, Zone> m_shown = new HashMap<>();

    /**
     * Create the task.
     *
     * @param _file       the zones
     * @param _zones      who holds them
     * @param _factions   the factions
     * @param _gains      pays the owners
     * @param _radar      finds the players
     * @param _views      show the zones
     * @param _experience rewards a player
     * @param _clock      the current date
     */
    ZoneTask(ZoneFile _file, Zones _zones, Factions _factions, ZoneGains _gains, ZoneRadar _radar, List<ZoneView> _views,
            BiConsumer<Player, ExperienceAction> _experience, Clock _clock)
    {
        this.m_file = _file;
        this.m_zones = _zones;
        this.m_factions = _factions;
        this.m_gains = _gains;
        this.m_radar = _radar;
        this.m_views = List.copyOf(_views);
        this.m_experience = _experience;
        this.m_clock = _clock;
    }

    @Override
    public void run()
    {
        Instant now = m_clock.instant();
        m_shown.values().removeIf(zone ->
        {
            boolean isDeleted = m_file.find(zone.id()).isEmpty();
            if (isDeleted)
            {
                m_captures.remove(zone.id());
                m_views.forEach(view -> view.remove(zone));
            }
            return isDeleted;
        });
        for (Zone zone : m_file.all())
        {
            m_gains.pay(zone, now);
            ZoneState state = advance(zone, now);
            m_shown.put(zone.id(), zone);
            m_views.forEach(view -> view.show(state));
        }
    }

    private ZoneState advance(Zone _zone, Instant _now)
    {
        Optional<Ownership> ownership = m_zones.ownerOf(_zone.id());
        Optional<Integer> owner = ownership.map(Ownership::faction);
        int total = _zone.captureSeconds();
        Capture capture = m_captures.computeIfAbsent(_zone.id(), id -> new Capture(owner, total));
        ZonePresence presence = m_radar.scan(_zone);
        int before = capture.points().percent(total);
        boolean isProtected = ownership.filter(held -> _now.isBefore(held.contestableAt(_zone))).isPresent();
        boolean isOpen = m_file.settings().schedule().isOpen(_now);
        if (isProtected)
        {
            capture.restart(owner, total);
        }
        else
        {
            capture.advance(presence.inside(), presence.supporting(), isOpen, owner, total);
        }
        CapturePoints points = capture.points();
        ZoneState state = new ZoneState(_zone, owner.flatMap(m_factions::find), points.faction().flatMap(m_factions::find),
                before, points.percent(total), isActive(points, owner, total, isOpen && !isProtected), presence);
        if (points.isComplete(total))
        {
            state.holder().ifPresent(faction -> complete(_zone, faction, capture, presence, _now));
        }
        return state;
    }

    private static boolean isActive(CapturePoints _points, Optional<Integer> _owner, int _total, boolean _canStart)
    {
        return _canStart || !_points.equals(CapturePoints.start(_owner, _total));
    }

    private void complete(Zone _zone, Faction _faction, Capture _capture, ZonePresence _presence, Instant _now)
    {
        m_zones.capture(_zone, _faction, _capture.participants(_faction.id()), _now);
        _presence.inside().get(_faction.id()).forEach(player ->
                m_experience.accept(Bukkit.getPlayer(player), ExperienceAction.ZONE_CAPTURE));
    }
}
