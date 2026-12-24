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
    REWARD_LATER("reward.later");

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
