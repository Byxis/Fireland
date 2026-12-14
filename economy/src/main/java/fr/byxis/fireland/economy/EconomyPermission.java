package fr.byxis.fireland.economy;

import fr.byxis.fireland.core.permission.PermissionNode;
import org.bukkit.permissions.Permissible;
import org.bukkit.permissions.PermissionDefault;

/**
 * The permissions of the economy module.
 */
public enum EconomyPermission implements PermissionNode
{
    /** See one's own pocket money. */
    MONEY_VIEW("fireland.money.view", PermissionDefault.TRUE, "See your own money with /balance"),
    /** See the pocket money of any player. */
    MONEY_OTHERS("fireland.money.others", PermissionDefault.OP, "See the money of any player"),
    /** See the richest players. */
    MONEY_TOP("fireland.money.top", PermissionDefault.TRUE, "See the richest players with /baltop"),
    /** Hide a player from the ranking. */
    MONEY_HIDE("fireland.money.hide", PermissionDefault.OP, "Hide a player from /baltop"),
    /** Send money to another player. */
    MONEY_PAY("fireland.money.pay", PermissionDefault.TRUE, "Send money to a player with /pay"),
    /** Change the pocket money of any player. */
    MONEY_MANAGE("fireland.money.manage", PermissionDefault.OP, "Give, take and set the money of a player"),
    /** See one's own tokens. */
    TOKENS_VIEW("fireland.tokens.view", PermissionDefault.TRUE, "See your own tokens with /tokens"),
    /** Change the tokens of any player. */
    TOKENS_MANAGE("fireland.tokens.manage", PermissionDefault.OP, "Give, take and set the tokens of a player"),
    /** See one's own invoices. */
    INVOICES_VIEW("fireland.invoices.view", PermissionDefault.TRUE, "See your own invoices with /invoices"),
    /** See the invoices of any player. */
    INVOICES_OTHERS("fireland.invoices.others", PermissionDefault.OP, "See the invoices of any player"),
    /** Open one's own bank anywhere, or the bank of a player for that player. */
    BANK_OPEN("fireland.bank.open", PermissionDefault.OP, "Open a bank without a banker"),
    /** See the bank of any player. */
    BANK_SEE("fireland.bank.see", PermissionDefault.OP, "See the bank of any player"),
    /** Change the money and the level of a bank. */
    BANK_SET("fireland.bank.set", PermissionDefault.OP, "Change the money and the level of a bank"),
    /** A second chest. */
    BANK_BONUS_1("fireland.bank.bonus.1", PermissionDefault.FALSE, "Have two times more slots in the bank"),
    /** A third chest. */
    BANK_BONUS_2("fireland.bank.bonus.2", PermissionDefault.FALSE, "Have three times more slots in the bank"),
    /** A fourth chest. */
    BANK_BONUS_3("fireland.bank.bonus.3", PermissionDefault.FALSE, "Have four times more slots in the bank"),
    /** See the active booster and the line. */
    BOOSTER_VIEW("fireland.booster.view", PermissionDefault.TRUE, "See the boosters with /booster"),
    /** Create a free booster and stop the active one. */
    BOOSTER_MANAGE("fireland.booster.manage", PermissionDefault.OP, "Create a free booster and stop the active one");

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
