package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the menus of the staff about the players.
 */
public enum SheetMessage implements MessageKey
{
    /** The title of the list. */
    LIST_TITLE("staff.list.title"),
    /** The name of a player. */
    LIST_PLAYER("staff.list.player"),
    /** The faction of a player. */
    LIST_FACTION("staff.list.faction"),
    /** The player has no faction. */
    LIST_NO_FACTION("staff.list.no-faction"),
    /** The kind of place. */
    LIST_AREA("staff.list.area"),
    /** What the clicks do. */
    LIST_CLICKS("staff.list.clicks"),
    /** Nobody else is connected. */
    LIST_EMPTY("staff.list.empty"),
    /** The button that ends the mode. */
    LIST_LEAVE("staff.list.leave"),
    /** The title of the sheet of a connected player. */
    TITLE("staff.sheet.title"),
    /** The title of the sheet of a player who is away. */
    TITLE_AWAY("staff.sheet.title-away"),
    /** The icon of the state. */
    STATE("staff.sheet.state"),
    /** The health. */
    HEALTH("staff.sheet.health"),
    /** The hunger. */
    FOOD("staff.sheet.food"),
    /** The thirst. */
    THIRST("staff.sheet.thirst"),
    /** The infection. */
    INFECTION("staff.sheet.infection"),
    /** A leg is broken. */
    LEG("staff.sheet.leg"),
    /** The stealth. */
    STEALTH("staff.sheet.stealth"),
    /** The icon of the combat. */
    COMBAT("staff.sheet.combat"),
    /** The time left. */
    COMBAT_TIME("staff.sheet.combat-time"),
    /** The last attacker. */
    COMBAT_ATTACKER("staff.sheet.combat-attacker"),
    /** The player is not in combat. */
    COMBAT_NONE("staff.sheet.combat-none"),
    /** The icon of the money. */
    MONEY("staff.sheet.money"),
    /** The pocket money. */
    MONEY_POCKET("staff.sheet.money-pocket"),
    /** The tokens. */
    MONEY_TOKENS("staff.sheet.money-tokens"),
    /** The level. */
    MONEY_LEVEL("staff.sheet.money-level"),
    /** The bounty. */
    MONEY_BOUNTY("staff.sheet.money-bounty"),
    /** The money of a player who is away is written in the chat. */
    MONEY_AWAY("staff.sheet.money-away"),
    /** The button of the bank. */
    BANK("staff.sheet.bank"),
    /** The button of the backpack. */
    BACKPACK("staff.sheet.backpack"),
    /** The icon that explains how to move an item. */
    MOVE("staff.sheet.move"),
    /** What a click on an item of the sheet does. */
    MOVE_TAKE("staff.sheet.move-take"),
    /** What a click on an item of the moderator does. */
    MOVE_GIVE("staff.sheet.move-give"),
    /** How many items each click moves. */
    MOVE_AMOUNT("staff.sheet.move-amount"),
    /** The inventory of the moderator is full. */
    FULL_MODERATOR("staff.sheet.full-moderator"),
    /** The inventory of the player is full. */
    FULL_PLAYER("staff.sheet.full-player"),
    /** The player is dead. */
    PLAYER_DEAD("staff.sheet.player-dead"),
    /** The button that goes to the player. */
    GO("staff.sheet.go"),
    /** When the player left. */
    AWAY_DATE("staff.sheet.away-date"),
    /** Where the player left. */
    AWAY_PLACE("staff.sheet.away-place"),
    /** An item that cannot be read. */
    UNREADABLE("staff.sheet.unreadable"),
    /** The player has no file. */
    NO_FILE("staff.sheet.no-file"),
    /** The file of the player cannot be read. */
    BROKEN_FILE("staff.sheet.broken-file"),
    /** The player disconnected. */
    PLAYER_LEFT("staff.sheet.player-left"),
    /** The player connected. */
    PLAYER_BACK("staff.sheet.player-back"),
    /** A moderator cannot open their own sheet. */
    SELF("staff.sheet.self");

    private final String m_path;

    SheetMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
