package fr.byxis.fireland.economy;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the economy module, except the {@link Reason}s.
 */
public enum EconomyMessage implements MessageKey
{
    /** The database did not answer. */
    UNAVAILABLE("economy.unavailable"),
    /** Nobody with this name ever joined. */
    UNKNOWN_PLAYER("economy.unknown-player"),
    /** The player must be connected. */
    NOT_CONNECTED("economy.not-connected"),
    /** The console cannot use this command. */
    PLAYERS_ONLY("economy.players-only"),
    /** The button of the next page. */
    NEXT_PAGE("economy.next-page"),
    /** The button of the previous page. */
    PREVIOUS_PAGE("economy.previous-page"),

    /** The tokens of the player. */
    TOKENS_BALANCE("tokens.balance"),
    /** A payment is done. */
    TOKENS_PAID("tokens.paid"),
    /** The price is too high. */
    TOKENS_NOT_ENOUGH("tokens.not-enough"),
    /** The staff changed the tokens of a player. */
    TOKENS_CHANGED("tokens.changed"),
    /** The player already had this number of tokens. */
    TOKENS_UNCHANGED("tokens.unchanged"),
    /** The change would make the balance negative, so the staff must confirm it. */
    TOKENS_CONFIRM("tokens.confirm"),

    /** The title of the menu of the invoices. */
    INVOICES_TITLE("invoices.title"),
    /** What the menu shows without any invoice. */
    INVOICES_EMPTY("invoices.empty"),
    /** The tokens of the player, in the menu. */
    INVOICES_BALANCE("invoices.balance"),
    /** The name of an invoice. */
    INVOICES_NUMBER("invoices.number"),
    /** Tokens that were given. */
    INVOICES_GIVEN("invoices.given"),
    /** Tokens that were taken. */
    INVOICES_TAKEN("invoices.taken"),
    /** Why the tokens moved. */
    INVOICES_REASON("invoices.reason"),
    /** What the tokens were for. */
    INVOICES_DETAIL("invoices.detail"),
    /** The balance after the change. */
    INVOICES_BALANCE_AFTER("invoices.balance-after"),
    /** Who asked for the change. */
    INVOICES_AUTHOR("invoices.author"),
    /** When the tokens moved. */
    INVOICES_DATE("invoices.date"),

    /** The items or the account of a bank could not be read. */
    BANK_UNAVAILABLE("bank.unavailable"),
    /** The title of the menu of a bank. */
    BANK_TITLE("bank.title"),
    /** The button of the money. */
    BANK_MONEY("bank.money.name"),
    /** What a left click does. */
    BANK_MONEY_DEPOSIT("bank.money.deposit"),
    /** What a right click does. */
    BANK_MONEY_WITHDRAW("bank.money.withdraw"),
    /** What the shift key does. */
    BANK_MONEY_ALL("bank.money.all"),
    /** Nothing can be deposited. */
    BANK_NO_DEPOSIT("bank.money.no-deposit"),
    /** Nothing can be withdrawn. */
    BANK_NO_WITHDRAWAL("bank.money.no-withdrawal"),
    /** The button of the next level. */
    BANK_UPGRADE("bank.upgrade.name"),
    /** The money that the next level can hold. */
    BANK_UPGRADE_MONEY("bank.upgrade.money"),
    /** The items that the next level can hold. */
    BANK_UPGRADE_SLOTS("bank.upgrade.slots"),
    /** There is no better level. */
    BANK_UPGRADE_MAXIMUM("bank.upgrade.maximum"),
    /** The bank has a new level. */
    BANK_UPGRADED("bank.upgrade.done"),
    /** The player cannot pay the next level. */
    BANK_TOO_EXPENSIVE("bank.upgrade.too-expensive"),
    /** The button of a chest. */
    BANK_CHEST("bank.chest.name"),
    /** The items that a chest can hold. */
    BANK_CHEST_SLOTS("bank.chest.slots"),
    /** How to unlock a chest. */
    BANK_CHEST_BONUS("bank.chest.bonus"),
    /** The title of an open chest. */
    BANK_CHEST_TITLE("bank.chest.title"),
    /** The chest is locked and empty. */
    BANK_CHEST_LOCKED("bank.chest.locked"),
    /** The slot cannot receive items. */
    BANK_SLOT_LOCKED("bank.chest.slot-locked"),
    /** The title of the bank of a player, for the staff. */
    BANK_INSPECTION_TITLE("bank.inspection.title"),
    /** The money and the level of a player, for the staff. */
    BANK_INSPECTION_ACCOUNT("bank.inspection.account"),
    /** The staff changed a bank. */
    BANK_CHANGED("bank.changed");

    private final String m_path;

    EconomyMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
