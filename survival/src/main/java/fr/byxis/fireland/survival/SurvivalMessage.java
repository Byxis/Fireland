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
    /** The battery of the lamp is empty. */
    LAMP_EMPTY("equipment.lamp-empty"),
    /** No parachute opens here. */
    PARACHUTE_FORBIDDEN("equipment.parachute-forbidden"),
    /** The parachute was used too many times. */
    PARACHUTE_BROKEN("equipment.parachute-broken"),
    /** Where the player is. */
    COMPASS_OWN_POSITION("equipment.compass-own-position"),
    /** Where a member of the faction is. */
    COMPASS_POSITION("equipment.compass-position");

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
