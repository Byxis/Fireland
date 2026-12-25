package fr.byxis.fireland.hub.map.menu;

import fr.byxis.fireland.hub.map.MapZone;
import fr.byxis.fireland.hub.map.MapZones;
import fr.byxis.fireland.hub.map.MapZoneMessage;
import fr.byxis.fireland.hub.map.ZoneState;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;

/**
 * A tab of the list of the zones.
 */
enum ZoneTab
{
    /** What the builders work on, with the zones that a reviewer gave back. */
    WORKS(MapZoneMessage.TAB_WORKS, "build_works", Material.LIGHT_BLUE_CONCRETE, ZoneState.BUILDING, ZoneState.REFUSED),
    /** What waits for a reviewer. */
    REVIEW(MapZoneMessage.TAB_REVIEW, "build_review", Material.YELLOW_CONCRETE, ZoneState.SUBMITTED),
    /** What comes with the next update. */
    READY(MapZoneMessage.TAB_READY, "build_ready", Material.LIME_CONCRETE, ZoneState.APPROVED);

    private final MapZoneMessage m_title;
    private final String m_drawing;
    private final Material m_icon;
    private final Set<ZoneState> m_states;

    ZoneTab(MapZoneMessage _title, String _drawing, Material _icon, ZoneState... _states)
    {
        this.m_title = _title;
        this.m_drawing = _drawing;
        this.m_icon = _icon;
        this.m_states = Set.of(_states);
    }

    /**
     * Get its name.
     *
     * @return the text, with the placeholder {@code count}
     */
    MapZoneMessage title()
    {
        return m_title;
    }

    /**
     * Get what is behind the menu when it is open.
     *
     * @return the name of the drawing in the resource pack
     */
    String drawing()
    {
        return m_drawing;
    }

    /**
     * Get its icon in a plain chest.
     *
     * @return the item
     */
    Material icon()
    {
        return m_icon;
    }

    /**
     * List its zones.
     *
     * @param _zones every zone
     * @return the ones of this tab, by name
     */
    List<MapZone> of(MapZones _zones)
    {
        return _zones.all().stream().filter(zone -> m_states.contains(zone.state())).toList();
    }
}
