package fr.byxis.fireland.progression;

import fr.byxis.fireland.core.permission.PermissionNode;
import org.bukkit.permissions.PermissionDefault;

/**
 * The permissions of the progression module. The ones of the paid ranks are {@code fireland.message.} and the name of
 * the rank in {@code rank-messages.yml}.
 */
public enum ProgressionPermission implements PermissionNode
{
    /** Change the level of a player. */
    LEVEL_MANAGE("fireland.level.manage", PermissionDefault.OP, "Change the level and the experience of a player"),
    /** Offer a change of nation to a player. */
    NATION_MANAGE("fireland.nation.manage", PermissionDefault.OP, "Offer a change of nation to a player"),
    /** Give new quests to a player. */
    QUESTS_MANAGE("fireland.quests.manage", PermissionDefault.OP, "Give new quests to a player"),
    /** Change the messages of the paid ranks. */
    RANK_MANAGE("fireland.rank.manage", PermissionDefault.OP, "Change the messages of the paid ranks");

    private final String m_path;
    private final PermissionDefault m_defaultValue;
    private final String m_description;

    ProgressionPermission(String _path, PermissionDefault _defaultValue, String _description)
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
