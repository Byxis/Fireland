package fr.byxis.fireland.hub;

import fr.byxis.fireland.core.permission.PermissionNode;
import org.bukkit.permissions.PermissionDefault;

/**
 * The permissions of the hub module.
 */
public enum HubPermission implements PermissionNode
{
    /** Warn everyone in the chat. */
    CHAT_EVERYONE("fireland.chat.everyone", PermissionDefault.OP, "Warn everyone with @everyone in the chat"),
    /** Plan or cancel a restart of the server. */
    RESTART_MANAGE("fireland.restart.manage", PermissionDefault.OP, "Plan or cancel a restart with /frestart");

    private final String m_path;
    private final PermissionDefault m_default;
    private final String m_description;

    HubPermission(String _path, PermissionDefault _default, String _description)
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
