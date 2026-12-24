package fr.byxis.fireland.faction.bunker;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the bunkers.
 */
public enum BunkerMessage implements MessageKey
{
    /** The player is in the bunker. */
    ENTERED("entered"),
    /** Those who are inside learn who enters. */
    SOMEONE_ENTERED("someone-entered"),
    /** The player is out of the bunker. */
    LEFT("left"),
    /** Those who are inside learn who leaves. */
    SOMEONE_LEFT("someone-left"),
    /** A player is invited. */
    INVITATION("invitation.received"),
    /** The invitation was sent. */
    INVITATION_SENT("invitation.sent"),
    /** Those who are inside will be taken out. */
    WORKS_SOON("works.soon"),
    /** The player waits for the end of the build. */
    BUILDING("works.building"),
    /** The members learn the new level. */
    UPGRADED("works.upgraded"),
    /** The members learn the new look. */
    SKIN_CHANGED("works.skin"),
    /** The player took what a machine made. */
    TAKEN("taken"),
    /** The title before an upgrade. */
    CONFIRM_UPGRADE("confirm.upgrade"),
    /** What an upgrade costs. */
    CONFIRM_PRICE("confirm.price"),
    /** What an upgrade costs, with tokens. */
    CONFIRM_PRICE_TOKENS("confirm.price-tokens"),
    /** The button in the menu of the faction. */
    BUTTON("button.open"),
    /** The level that the faction needs. */
    BUTTON_LOCKED("button.locked"),
    /** The title of the menu. */
    MENU_TITLE("menu.title"),
    /** Leaves the bunker. */
    MENU_LEAVE("menu.leave"),
    /** Opens the looks. */
    MENU_SKINS("menu.skins"),
    /** Opens the players to invite. */
    MENU_INVITE("menu.invite"),
    /** Only the leader can do it. */
    MENU_LEADER("menu.leader"),
    /** Only a moderator or the leader can do it. */
    MENU_MODERATOR("menu.moderator"),
    /** The next level. */
    UPGRADE("upgrade.next"),
    /** There is no other level. */
    UPGRADE_LAST("upgrade.last"),
    /** What the treasury pays. */
    UPGRADE_MONEY("upgrade.money"),
    /** What the leader pays. */
    UPGRADE_TOKENS("upgrade.tokens"),
    /** The level that the faction needs. */
    UPGRADE_FACTION("upgrade.faction"),
    /** The chests before and after. */
    UPGRADE_CHESTS("upgrade.chests"),
    /** A machine makes more. */
    UPGRADE_PRODUCT("upgrade.product"),
    /** Only the look changes. */
    UPGRADE_LOOK("upgrade.look"),
    /** The title of the looks. */
    SKINS_TITLE("skins.title"),
    /** The name of a look. */
    SKIN_NAME("skins.name"),
    /** The look of the bunker. */
    SKIN_EQUIPPED("skins.equipped"),
    /** The leader does not own the look. */
    SKIN_LOCKED("skins.locked"),
    /** The look has no schematic for this level. */
    SKIN_MISSING("skins.missing"),
    /** The look can be chosen. */
    SKIN_READY("skins.ready"),
    /** When another look can be chosen. */
    SKIN_WAIT("skins.wait"),
    /** The title of the players to invite. */
    INVITE_TITLE("invite.title"),
    /** Invites a player. */
    INVITE_PLAYER("invite.player"),
    /** The previous page. */
    INVITE_PREVIOUS("invite.previous"),
    /** The next page. */
    INVITE_NEXT("invite.next"),
    /** The title of the kitchen. */
    MACHINE_KITCHEN("machine.kitchen"),
    /** The title of the workshop. */
    MACHINE_WORKSHOP("machine.workshop"),
    /** The title of the laboratory. */
    MACHINE_LABORATORY("machine.laboratory"),
    /** What the machine holds. */
    MACHINE_COUNT("machine.count"),
    /** Takes what the machine made. */
    MACHINE_TAKE("machine.take"),
    /** The level that the machine needs. */
    MACHINE_LOCKED("machine.locked"),
    /** The title of the chests. */
    CHESTS_TITLE("chests.title"),
    /** A chest that can be opened. */
    CHEST("chests.open"),
    /** A chest that needs a higher level. */
    CHEST_CLOSED("chests.locked"),
    /** The level and the place of a bunker. */
    INFO("info.level"),
    /** Who is in a bunker. */
    INFO_PLAYERS("info.players"),
    /** The faction has no bunker yet. */
    INFO_NONE("info.none"),
    /** The staff changed the level of a bunker. */
    STAFF_LEVEL("staff.level"),
    /** The staff invited a visitor. */
    STAFF_INVITED("staff.invited"),
    /** A visitor is invited by the staff. */
    STAFF_INVITATION("staff.invitation");

    private final String m_path;

    BunkerMessage(String _path)
    {
        this.m_path = "bunker." + _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
