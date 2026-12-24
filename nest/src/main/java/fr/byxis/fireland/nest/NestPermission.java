package fr.byxis.fireland.nest;

import fr.byxis.fireland.core.permission.PermissionNode;
import org.bukkit.permissions.PermissionDefault;

/**
 * The permissions of the nest module.
 */
public enum NestPermission implements PermissionNode
{
    /** Use every command of the nests. */
    MANAGE("manage", "Use every command of the nests");

    private static final String PREFIX = "fireland.nest.";

    private final String m_path;
    private final String m_description;

    NestPermission(String _path, String _description)
    {
        this.m_path = PREFIX + _path;
        this.m_description = _description;
    }

    /**
     * Get the permission that a player needs to enter a nest. A rank or a quest gives it.
     *
     * @param _nest the identifier of the nest
     * @return the full name of the permission
     */
    public static String accessTo(String _nest)
    {
        return PREFIX + "access." + _nest;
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
