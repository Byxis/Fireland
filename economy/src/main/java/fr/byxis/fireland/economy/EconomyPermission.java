package fr.byxis.fireland.economy;

import fr.byxis.fireland.core.permission.PermissionNode;
import org.bukkit.permissions.Permissible;
import org.bukkit.permissions.PermissionDefault;

/**
 * The permissions of the economy module.
 */
public enum EconomyPermission implements PermissionNode
{
    /** See one's own tokens. */
    TOKENS_VIEW("fireland.tokens.view", PermissionDefault.TRUE, "See your own tokens with /tokens"),
    /** Change the tokens of any player. */
    TOKENS_MANAGE("fireland.tokens.manage", PermissionDefault.OP, "Give, take and set the tokens of a player"),
    /** See one's own invoices. */
    INVOICES_VIEW("fireland.invoices.view", PermissionDefault.TRUE, "See your own invoices with /invoices"),
    /** See the invoices of any player. */
    INVOICES_OTHERS("fireland.invoices.others", PermissionDefault.OP, "See the invoices of any player");

    private final String m_path;
    private final PermissionDefault m_defaultValue;
    private final String m_description;

    EconomyPermission(String _path, PermissionDefault _defaultValue, String _description)
    {
        this.m_path = _path;
        this.m_defaultValue = _defaultValue;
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
        return m_defaultValue;
    }

    @Override
    public String description()
    {
        return m_description;
    }
}
