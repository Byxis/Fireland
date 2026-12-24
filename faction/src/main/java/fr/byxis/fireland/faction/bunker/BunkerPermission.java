package fr.byxis.fireland.faction.bunker;

import fr.byxis.fireland.core.permission.PermissionNode;
import org.bukkit.permissions.PermissionDefault;

/**
 * The permissions of the bunkers. The ones of the looks come from the file.
 */
public enum BunkerPermission implements PermissionNode
{
    /** Enter every bunker, open its chests and read its state. */
    MANAGE("fireland.bunker.manage", PermissionDefault.OP, "Enter every bunker, and use its chests and its machines");

    private final String m_path;
    private final PermissionDefault m_default;
    private final String m_description;

    BunkerPermission(String _path, PermissionDefault _default, String _description)
    {
        this.m_path = _path;
        this.m_default = _default;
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
        return m_default;
    }

    @Override
    public String description()
    {
        return m_description;
    }
}
