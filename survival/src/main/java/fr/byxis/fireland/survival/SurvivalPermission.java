package fr.byxis.fireland.survival;

import fr.byxis.fireland.core.permission.PermissionNode;
import org.bukkit.permissions.Permissible;
import org.bukkit.permissions.PermissionDefault;

/**
 * The permissions of the survival module.
 */
public enum SurvivalPermission implements PermissionNode
{
    /** Change the thirst of a player. */
    THIRST_SET("fireland.thirst.set", PermissionDefault.OP, "Change the thirst of a player with /thirst"),
    /** Look into the backpacks of a player. */
    BACKPACK_SEE("fireland.backpack.see", PermissionDefault.OP, "Look into the backpacks of a player with /backpack"),
    /** Infect a player. */
    INFECTION_GIVE("fireland.infection.give", PermissionDefault.OP, "Infect a player with /infection give"),
    /** Heal the infection of a player. */
    INFECTION_CURE("fireland.infection.cure", PermissionDefault.OP, "Heal a player with /infection cure"),
    /** Read and change the season. */
    SEASON_SET("fireland.season.set", PermissionDefault.OP, "Read and change the season with /season"),
    /** Purify a bottle of water every 45 minutes. */
    PURIFY_1("fireland.thirst.1", PermissionDefault.FALSE, "Purify a bottle of water every 45 minutes"),
    /** Purify a bottle of water every 30 minutes. */
    PURIFY_2("fireland.thirst.2", PermissionDefault.FALSE, "Purify a bottle of water every 30 minutes"),
    /** Purify a bottle of water every 15 minutes. */
    PURIFY_3("fireland.thirst.3", PermissionDefault.FALSE, "Purify a bottle of water every 15 minutes");

    private final String m_path;
    private final PermissionDefault m_default;
    private final String m_description;

    SurvivalPermission(String _path, PermissionDefault _default, String _description)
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
