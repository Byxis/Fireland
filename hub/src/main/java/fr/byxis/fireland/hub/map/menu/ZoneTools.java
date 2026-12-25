package fr.byxis.fireland.hub.map.menu;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.building.BuildMode;
import fr.byxis.fireland.hub.map.MapZones;
import fr.byxis.fireland.hub.map.ZoneEditor;
import fr.byxis.fireland.hub.map.ZoneReview;
import fr.byxis.fireland.hub.map.border.BorderPainter;
import fr.byxis.fireland.hub.map.border.ZoneBorders;
import org.bukkit.Server;
import org.bukkit.plugin.Plugin;

/**
 * What the builders see of the zones in the game: the menu, the borders and the tool that chooses the corners.
 */
public class ZoneTools
{
    private final Plugin m_plugin;
    private final ZoneSketches m_sketches;
    private final ZoneBorders m_borders;
    private final ZoneMenu m_menu;

    /**
     * Create the tools.
     *
     * @param _plugin   the plugin that owns the listener and the task
     * @param _mode     tells who builds
     * @param _zones    every zone
     * @param _editor   creates and resizes the zones
     * @param _review   submits, approves and refuses
     * @param _messages the texts
     */
    public ZoneTools(Plugin _plugin, BuildMode _mode, MapZones _zones, ZoneEditor _editor, ZoneReview _review,
                     Messages _messages)
    {
        this.m_plugin = _plugin;
        ZoneQuestions questions = new ZoneDialogs(_messages);
        this.m_sketches = new ZoneSketches(_plugin, _mode, _zones, _editor, questions, ZoneSketches::lookAt, _messages);
        this.m_borders = new ZoneBorders(_plugin, _mode, _zones, m_sketches::areaOf, new BorderPainter(_plugin, _messages));
        this.m_menu = new ZoneMenu(_zones, new ZoneSheet(_zones, _editor, _review, m_sketches, questions, _messages),
                m_sketches, m_borders, _messages);
    }

    /**
     * Start the listener and the task.
     */
    public void start()
    {
        Server server = m_plugin.getServer();
        server.getPluginManager().registerEvents(new SketchListener(m_sketches, m_borders), m_plugin);
        server.getScheduler().runTaskTimer(m_plugin, m_borders::run, ZoneBorders.PERIOD_TICKS, ZoneBorders.PERIOD_TICKS);
    }

    /**
     * Get the menu.
     *
     * @return the menu of the builders
     */
    public ZoneMenu menu()
    {
        return m_menu;
    }

    /**
     * Get the choice of the corners.
     *
     * @return what a builder is choosing
     */
    public ZoneSketches sketches()
    {
        return m_sketches;
    }
}
