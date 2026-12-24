package fr.byxis.fireland.faction;

import fr.byxis.fireland.core.permission.PermissionNode;
import org.bukkit.permissions.PermissionDefault;

/**
 * The permissions of the faction module.
 */
public enum FactionPermission implements PermissionNode
{
    /** Create, join and manage a faction. */
    USE("fireland.faction.use", PermissionDefault.TRUE, "Use the factions"),
    /** Choose the color of a faction. */
    COLOR("fireland.faction.color", PermissionDefault.OP, "Choose the color of your faction"),
    /** Help a faction without its leader. */
    MANAGE("fireland.faction.manage", PermissionDefault.OP, "Change the members, the money and the level of a faction, or disband it"),
    /** Place the capture zones. */
    ZONE("fireland.zone.manage", PermissionDefault.OP, "Create, change and delete the capture zones"),
    /** Test the bounties alone. */
    BOUNTY_SELF("fireland.bounty.self", PermissionDefault.FALSE, "Put a bounty on yourself, for the tests");

    private final String m_path;
    private final PermissionDefault m_defaultValue;
    private final String m_description;

    FactionPermission(String _path, PermissionDefault _defaultValue, String _description)
    {
        this.m_path = _path;
        this.m_defaultValue = _defaultValue;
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
        return m_defaultValue;
    }

    @Override
    public String description()
    {
        return m_description;
    }
}
