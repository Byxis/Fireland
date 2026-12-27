package fr.byxis.fireland.trade;

import fr.byxis.fireland.core.permission.PermissionNode;
import org.bukkit.permissions.Permissible;
import org.bukkit.permissions.PermissionDefault;

/**
 * The permissions of the trade module.
 */
public enum TradePermission implements PermissionNode
{
    /** Choose the skins on sale. */
    SKINS_MANAGE("fireland.skins.manage", PermissionDefault.OP, "Choose the skins on sale with /skins"),
    /** Take the articles of a shop for free, in creative mode. */
    FREE("fireland.shop.free", PermissionDefault.OP, "Take the articles of a shop for free in creative mode");

    private final String m_path;
    private final PermissionDefault m_default;
    private final String m_description;

    TradePermission(String _path, PermissionDefault _default, String _description)
    {
        this.m_path = _path;
        this.m_default = _default;
        this.m_description = _description;
    }

    /**
     * Check this permission.
     *
     * @param _sender who wants to do something
     * @return whether it is allowed
     */
    public boolean isGivenTo(Permissible _sender)
    {
        return _sender.hasPermission(m_path);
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
