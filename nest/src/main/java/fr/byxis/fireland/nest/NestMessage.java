package fr.byxis.fireland.nest;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the nest module.
 */
public enum NestMessage implements MessageKey
{
    /** A player arrives in the hall. */
    GROUP_WELCOME("group.welcome"),
    /** A player joins the group. */
    GROUP_JOINED("group.joined"),
    /** A player is no longer in the group. */
    GROUP_LEFT("group.left"),
    /** The group has a new leader. */
    GROUP_LEADER("group.leader"),
    /** How long the group can still stay. */
    GROUP_MINUTES_LEFT("group.minutes-left"),
    /** The expedition starts. */
    EXPEDITION_STARTED("expedition.started"),
    /** The group succeeded. */
    EXPEDITION_WON("expedition.won"),
    /** A side mission starts. */
    EXPEDITION_SIDE_MISSION("expedition.side-mission"),
    /** The group stayed too long in the hall. */
    CLOSED_HALL("closed.hall"),
    /** The time to open the chests is over. */
    CLOSED_CHESTS("closed.chests"),
    /** The expedition lasted too long. */
    CLOSED_TOO_LONG("closed.too-long"),
    /** The staff closed the nest, or the server stops. */
    CLOSED_BY_STAFF("closed.by-staff"),
    /** The tokens of the reward. */
    REWARD_TOKENS("reward.tokens"),
    /** The trophy of the reward. */
    REWARD_ITEM("reward.item"),
    /** The pet of the reward. */
    REWARD_PET("reward.pet"),
    /** The player only receives the chests. */
    REWARD_LATER("reward.later"),
    /** Something is refused, with its reason. */
    REFUSED("refused.message"),
    /** The player succeeded too recently. */
    REFUSED_WAITING("refused.waiting"),
    /** The level is too low. */
    REFUSED_LEVEL("refused.level"),
    /** An item is missing. */
    REFUSED_ITEM("refused.item"),
    /** A player is invited. */
    INVITATION_RECEIVED("invitation.received"),
    /** The invitation was sent. */
    INVITATION_SENT("invitation.sent"),
    /** The player already has an invitation. */
    INVITATION_PENDING("invitation.pending"),
    /** The player cannot be invited. */
    INVITATION_REFUSED("invitation.refused"),
    /** The title of the menu of a group. */
    MENU_TITLE("menu.title"),
    /** The number of members. */
    MENU_MEMBERS("menu.members"),
    /** The leader in the list. */
    MENU_LEADER("menu.leader"),
    /** A member in the list. */
    MENU_MEMBER("menu.member"),
    /** The button that starts the expedition. */
    MENU_START("menu.start"),
    /** The button that opens the invitations. */
    MENU_INVITE("menu.invite"),
    /** The button that leaves the group. */
    MENU_LEAVE("menu.leave"),
    /** The title of the invitations. */
    INVITE_TITLE("invite.title"),
    /** A member of the faction. */
    INVITE_PLAYER("invite.player"),
    /** How to invite a member. */
    INVITE_CLICK("invite.click"),
    /** A member is not connected. */
    INVITE_AWAY("invite.away"),
    /** The title of the difficulties. */
    DIFFICULTY_TITLE("difficulty.title"),
    /** The inventory is kept. */
    DIFFICULTY_FORGIVING("difficulty.forgiving"),
    /** The inventory is lost. */
    DIFFICULTY_DEADLY("difficulty.deadly"),
    /** A member can leave. */
    DIFFICULTY_CAN_LEAVE("difficulty.can-leave"),
    /** Nobody leaves. */
    DIFFICULTY_NO_WAY_OUT("difficulty.no-way-out"),
    /** The chests are better. */
    DIFFICULTY_LOOTS("difficulty.loots"),
    /** There are more tokens. */
    DIFFICULTY_TOKENS("difficulty.tokens"),
    /** The blood moon is not up. */
    DIFFICULTY_WAIT_FOR_MOON("difficulty.wait-for-moon"),
    /** The title of the calendar. */
    CALENDAR_TITLE("calendar.title"),
    /** A nest in the calendar. */
    CALENDAR_NEST("calendar.nest"),
    /** The nest is open. */
    CALENDAR_OPEN("calendar.open"),
    /** The staff closed the nest. */
    CALENDAR_CLOSED("calendar.closed"),
    /** The nest is not open on this day. */
    CALENDAR_NOT_TODAY("calendar.not-today"),
    /** A group is inside. */
    CALENDAR_OCCUPIED("calendar.occupied"),
    /** The days when the nest is open. */
    CALENDAR_DAYS("calendar.days"),
    /** The difficulty of the nest. */
    CALENDAR_RATING("calendar.rating"),
    /** The tokens of the nest. */
    CALENDAR_TOKENS("calendar.tokens"),
    /** The player can receive the reward. */
    CALENDAR_REWARD_DUE("calendar.reward-due"),
    /** The player already received the reward. */
    CALENDAR_REWARD_LATER("calendar.reward-later"),
    /** Some minutes. */
    TIME_MINUTES("time.minutes"),
    /** Some hours. */
    TIME_HOURS("time.hours"),
    /** Some days. */
    TIME_DAYS("time.days");

    private final String m_path;

    NestMessage(String _path)
    {
        this.m_path = "nest." + _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
