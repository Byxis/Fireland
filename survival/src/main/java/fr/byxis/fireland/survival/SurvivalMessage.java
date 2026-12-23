package fr.byxis.fireland.survival;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the survival module.
 */
public enum SurvivalMessage implements MessageKey
{
    /** The gauge is empty. */
    THIRSTY("thirst.thirsty"),
    /** A bottle was purified for free. */
    PURIFIED("thirst.purified"),
    /** The next free purification is ready. */
    PURIFICATION_READY("thirst.purification-ready"),
    /** The staff changed the thirst of a player. */
    THIRST_CHANGED("thirst.changed"),
    /** A fall broke the leg of the player. */
    LEG_BROKEN("injury.leg-broken"),
    /** The morphine would do nothing, so it is kept. */
    LEG_NOT_BROKEN("injury.not-broken"),
    /** The player healed their own leg. */
    LEG_HEALED("injury.healed"),
    /** The player healed the leg of a friend. */
    FRIEND_HEALED("injury.friend-healed"),
    /** A friend healed the leg of the player. */
    HEALED_BY_FRIEND("injury.healed-by-friend");

    private final String m_path;

    SurvivalMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
