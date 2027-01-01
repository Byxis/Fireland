package fr.byxis.fireland.items;

import fr.byxis.fireland.core.permission.PermissionNode;
import org.bukkit.permissions.PermissionDefault;

/**
 * The permissions of the items module.
 */
public enum ItemsPermission implements PermissionNode
{
    /** Replace the old items of PhatLoots, which writes its files. */
    GIVE_ITEMS("fireland.item.give", "Give any item with /items give"),
    CONVERT_ITEMS("fireland.item.convert", "Convert the items of PhatLoots with /items convert-loots");

    private final String m_path;
    private final String m_description;

    ItemsPermission(String _path, String _description)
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
