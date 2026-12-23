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
    /** The staff asked for the season. */
    SEASON_CURRENT("season.current"),
    /** The staff changed the season. */
    SEASON_CHANGED("season.changed");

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
