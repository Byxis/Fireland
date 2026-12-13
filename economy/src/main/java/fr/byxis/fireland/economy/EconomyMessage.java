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
    INVOICES_DATE("invoices.date");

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
