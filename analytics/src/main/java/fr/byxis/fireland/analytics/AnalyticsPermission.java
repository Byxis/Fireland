package fr.byxis.fireland.analytics;

import fr.byxis.fireland.core.permission.PermissionNode;
import org.bukkit.permissions.PermissionDefault;

/**
 * The permissions of the analytics module.
 */
public enum AnalyticsPermission implements PermissionNode
{
    /** Read the statistics. */
    VIEW("fireland.analytics.view", "Read the statistics with /stats"),
    /** Draw the maps and the heatmaps, which costs time to the server. */
    MAP("fireland.analytics.map", "Draw maps and heatmaps with /stats");

    private final String m_path;
    private final String m_description;

    AnalyticsPermission(String _path, String _description)
    {
        this.m_path = _path;
        this.m_description = _description;
    }

    @Override
    public String path()
    {
        return m_path;
    }

    @Override
    public PermissionDefault defaultValue()
    {
        return PermissionDefault.OP;
    }

    @Override
    public String description()
    {
        return m_description;
    }
}
