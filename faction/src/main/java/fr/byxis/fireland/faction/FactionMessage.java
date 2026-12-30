package fr.byxis.fireland.faction;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the faction module.
 */
public enum FactionMessage implements MessageKey
{
    /** Everyone learns that a faction was created. */
    ANNOUNCE_CREATED("announce.created"),
    /** Everyone learns that a faction no longer exists. */
    ANNOUNCE_DISBANDED("announce.disbanded"),
    /** The members learn that a player joined. */
    MEMBER_JOINED("member.joined"),
    /** The members learn that a player left. */
    MEMBER_LEFT("member.left"),
    /** The members learn that a player was kicked. */
    MEMBER_KICKED("member.kicked"),
    /** The members learn the new role of a player. */
    MEMBER_ROLE("member.role"),
    /** The player is no longer in a faction. */
    YOU_LEFT("you.left"),
    /** The player was kicked. */
    YOU_KICKED("you.kicked"),
    /** A player is invited. */
    INVITATION("invitation.received"),
    /** The invitation was sent. */
    INVITATION_SENT("invitation.sent"),
    /** A player deposited money. */
    MONEY_DEPOSITED("money.deposited"),
    /** The leader withdrew money. */
    MONEY_WITHDRAWN("money.withdrawn"),
    /** The members learn the new level. */
    CHANGED_LEVEL("changed.level"),
    /** The members learn what was bought. */
    CHANGED_PERK("changed.perk"),
    /** The members learn the new name. */
    CHANGED_NAME("changed.name"),
    /** The members learn the new color. */
    CHANGED_COLOR("changed.color"),
    /** The members can hurt each other. */
    FRIENDLY_FIRE_ON("friendly-fire.enabled"),
    /** The members cannot hurt each other. */
    FRIENDLY_FIRE_OFF("friendly-fire.disabled"),
    /** No faction has this name. */
    UNKNOWN("unknown"),
    /** No perk has this name. */
    UNKNOWN_PERK("unknown-perk"),
    /** The staff changed a faction. */
    STAFF_DONE("staff.done"),
    /** The staff added money to a faction. */
    STAFF_DEPOSITED("staff.deposited"),
    /** A message of the private chat of a faction. */
    CHAT_LINE("chat"),
    /** The first line about a faction. */
    INFO_TITLE("info.title"),
    /** When a faction was created. */
    INFO_CREATED("info.created"),
    /** How many members a faction has. */
    INFO_MEMBERS("info.members"),
    /** The money of a faction. */
    INFO_MONEY("info.money"),
    /** The players who have a role. */
    INFO_ROLE("info.role"),
    /** The first line of the list of the factions. */
    LIST_TITLE("list.title"),
    /** One faction of the list. */
    LIST_LINE("list.line"),
    /** Shows the previous page. */
    LIST_PREVIOUS("list.previous"),
    /** Shows the next page. */
    LIST_NEXT("list.next"),
    /** There is no faction. */
    LIST_EMPTY("list.empty"),
    /** The title of the menu of a faction. */
    MENU_TITLE("menu.title"),
    /** The button to leave. */
    MENU_LEAVE("menu.leave"),
    /** The button to disband. */
    MENU_DISBAND("menu.disband"),
    /** The role of the reader. */
    MENU_ROLE("menu.role"),
    /** The button of the members. */
    MENU_MEMBERS("menu.members"),
    /** The name of the leader. */
    MENU_LEADER("menu.leader"),
    /** The button of the treasury. */
    MENU_MONEY("menu.money"),
    /** How to deposit. */
    MENU_DEPOSIT("menu.deposit"),
    /** How to withdraw. */
    MENU_WITHDRAW("menu.withdraw"),
    /** The button of the upgrades. */
    MENU_UPGRADES("menu.upgrades"),
    /** Only the leader can use the button. */
    MENU_LEADER_ONLY("menu.leader-only"),
    /** The title of the menu of the members. */
    MEMBERS_TITLE("members.title"),
    /** A connected member. */
    MEMBERS_ONLINE("members.online"),
    /** A member who is away. */
    MEMBERS_OFFLINE("members.offline"),
    /** When a member joined. */
    MEMBERS_SINCE("members.since"),
    /** The title of the menu of the upgrades. */
    UPGRADES_TITLE("upgrades.title"),
    /** The button of the next level. */
    UPGRADES_LEVEL("upgrades.level"),
    /** The faction has the last level. */
    UPGRADES_LAST("upgrades.last"),
    /** The price of an upgrade. */
    UPGRADES_PRICE("upgrades.price"),
    /** The money of the next level. */
    UPGRADES_MONEY("upgrades.money"),
    /** The members of the next level. */
    UPGRADES_MEMBERS("upgrades.members"),
    /** The level that a perk needs. */
    UPGRADES_NEEDS("upgrades.needs"),
    /** The perk is bought. */
    UPGRADES_OWNED("upgrades.owned"),
    /** The members are protected, a click changes it. */
    UPGRADES_TOGGLE_OFF("upgrades.toggle-off"),
    /** The members are not protected, a click changes it. */
    UPGRADES_TOGGLE_ON("upgrades.toggle-on"),
    /** The button of the color. */
    UPGRADES_COLOR("upgrades.color"),
    /** Who can change the color. */
    UPGRADES_COLOR_NEEDS("upgrades.color-needs"),
    /** The title of the menu of the colors. */
    COLOR_TITLE("color.title"),
    /** The title before the end of a faction. */
    CONFIRM_DISBAND("confirm.disband"),
    /** What is lost with the faction. */
    CONFIRM_DISBAND_LOSS("confirm.disband-loss"),
    /** The title before another leader. */
    CONFIRM_LEADER("confirm.leader"),
    /** What the old leader becomes. */
    CONFIRM_LEADER_LOSS("confirm.leader-loss"),
    /** Accepts. */
    CONFIRM_ACCEPT("confirm.accept"),
    /** Refuses. */
    CONFIRM_CANCEL("confirm.cancel");

    private final String m_path;

    FactionMessage(String _path)
    {
        this.m_path = "faction." + _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
