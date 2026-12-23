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
    /** The player carries more than one backpack. */
    BACKPACK_TOO_MANY("backpack.too-many"),
    /** A backpack cannot go in another one. */
    BACKPACK_INSIDE_ANOTHER("backpack.inside-another"),
    /** A filled backpack cannot go in this inventory. */
    BACKPACK_FILLED("backpack.filled"),
    /** The content could not be read. */
    BACKPACK_UNAVAILABLE("backpack.unavailable"),
    /** How many backpacks a player carries. */
    BACKPACK_COUNT("backpack.count"),
    /** The backpack was never opened, so it is empty. */
    BACKPACK_NEVER_OPENED("backpack.never-opened");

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
