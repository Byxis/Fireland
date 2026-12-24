package fr.byxis.fireland.economy;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the economy module, except the {@link Reason}s.
 */
public enum EconomyMessage implements MessageKey
{
    /** The database did not answer. */
    UNAVAILABLE("economy.unavailable"),
    /** The button of the next page. */
    NEXT_PAGE("economy.next-page"),
    /** The button of the previous page. */
    PREVIOUS_PAGE("economy.previous-page"),

    /** The pocket money of the player. */
    MONEY_BALANCE("money.balance"),
    /** The pocket money of another player. */
    MONEY_BALANCE_OTHER("money.balance-other"),
    /** Money was sent to another player. */
    MONEY_SENT("money.sent"),
    /** Money came from another player. */
    MONEY_RECEIVED("money.received"),
    /** The staff or another plugin gave money. */
    MONEY_GIVEN("money.given"),
    /** The player does not have this much. */
    MONEY_NOT_ENOUGH("money.not-enough"),
    /** The player tried to send money to themselves. */
    MONEY_SELF("money.self"),
    /** The title of the ranking of the richest players. */
    MONEY_TOP_TITLE("money.top.title"),
    /** One player of the ranking. */
    MONEY_TOP_LINE("money.top.line"),
    /** A player is hidden from the ranking. */
    MONEY_TOP_HIDE("money.top.hide"),
    /** A player is in the ranking again. */
    MONEY_TOP_SHOW("money.top.show"),
    /** The player was already hidden, or already shown. */
    MONEY_TOP_UNCHANGED("money.top.unchanged"),
    /** The names of the hidden players. */
    MONEY_TOP_HIDDEN("money.top.hidden"),
    /** Nobody is hidden. */
    MONEY_TOP_NOBODY("money.top.nobody"),
    /** The staff changed the money of a player. */
    MONEY_CHANGED("money.changed"),
    /** The balance would be negative or too high. */
    MONEY_REFUSED("money.refused"),

    /** The tokens of the player. */
    TOKENS_BALANCE("tokens.balance"),
    /** The tokens of the player could not be read. */
    TOKENS_UNAVAILABLE("tokens.unavailable"),
    /** A payment is done. */
    TOKENS_PAID("tokens.paid"),
    /** What was paid is given at the next start of the server. */
    TOKENS_LATE("tokens.late"),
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
    /** The invoice waits for the save of the world. */
    INVOICES_PENDING("invoices.pending"),
    /** A crash cancelled the invoice. */
    INVOICES_CANCELLED("invoices.cancelled"),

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
    /** The rank that unlocks a chest. */
    BANK_CHEST_RANK("bank.chest.rank"),
    /** The level that unlocks a chest. */
    BANK_CHEST_LEVEL("bank.chest.level"),
    /** The players without a rank. */
    BANK_RANK_NONE("bank.rank.none"),
    /** The first rank. */
    BANK_RANK_MERCENARY("bank.rank.mercenary"),
    /** The second rank. */
    BANK_RANK_STRATEGIST("bank.rank.strategist"),
    /** The best rank. */
    BANK_RANK_VETERAN("bank.rank.veteran"),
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
    BANK_CHANGED("bank.changed"),

    /** The title of the menu of the boosters. */
    BOOSTER_TITLE("booster.title"),
    /** No booster is active. */
    BOOSTER_NONE("booster.none"),
    /** The active booster. */
    BOOSTER_ACTIVE("booster.active"),
    /** A booster of the line. */
    BOOSTER_WAITING("booster.waiting"),
    /** Who bought a booster. */
    BOOSTER_BUYER("booster.buyer"),
    /** When the active booster ends. */
    BOOSTER_REMAINING("booster.remaining"),
    /** How to give up a booster. */
    BOOSTER_CANCEL("booster.cancel"),
    /** A booster was given up. */
    BOOSTER_CANCELLED("booster.cancelled"),
    /** The booster already started. */
    BOOSTER_TOO_LATE("booster.too-late"),
    /** The name of a level. */
    BOOSTER_LEVEL("booster.level"),
    /** The bonus of experience. */
    BOOSTER_EXPERIENCE("booster.experience"),
    /** The money of the creatures. */
    BOOSTER_MONEY("booster.money"),
    /** The bonus on the killed players. */
    BOOSTER_KILLS("booster.kills"),
    /** The bonus on the loots. */
    BOOSTER_LOOTS("booster.loots"),
    /** A booster for sale. */
    BOOSTER_OFFER("booster.offer"),
    /** The price of a booster. */
    BOOSTER_PRICE("booster.price"),
    /** A booster was bought and started. */
    BOOSTER_BOUGHT("booster.bought"),
    /** A booster was bought and waits. */
    BOOSTER_QUEUED("booster.queued"),
    /** A booster was paid but could not be stored. */
    BOOSTER_REFUNDED("booster.refunded"),
    /** The staff created a booster. */
    BOOSTER_CREATED("booster.created"),
    /** The staff stopped the active booster. */
    BOOSTER_STOPPED("booster.stopped"),
    /** Everyone learns that a booster starts. */
    BOOSTER_STARTED("booster.started"),
    /** Everyone learns that a booster ends. */
    BOOSTER_ENDED("booster.ended"),
    /** A creature gave money. */
    BOOSTER_CREATURE("booster.creature"),

    /** The money lost by a player who dies. */
    DEATH_LOSS("death.loss"),
    /** The money won by the player who killed another one. */
    DEATH_GAIN("death.gain");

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
