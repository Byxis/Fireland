package fr.byxis.fireland.hub;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the hub module.
 */
public enum HubMessage implements MessageKey
{
    /** The player chose a language. */
    LANGUAGE_CHANGED("language.changed"),
    /** The game of the player decides the language again. */
    LANGUAGE_AUTOMATIC("language.automatic"),
    /** The server restarts in some time. */
    RESTART_ANNOUNCED("restart.announced"),
    /** The title of the bar that shows the time left. */
    RESTART_BAR("restart.bar"),
    /** The planned restart is cancelled. */
    RESTART_CANCELLED("restart.cancelled"),
    /** There is no restart to cancel. */
    RESTART_NOT_PLANNED("restart.not-planned"),
    /** Why the players are disconnected at the end. */
    RESTART_KICK("restart.kick"),
    /** The night vision is on. */
    VISION_ON("staff.vision.enabled"),
    /** The night vision is off. */
    VISION_OFF("staff.vision.disabled"),
    /** The speed of the flight changed. */
    FLY_CHANGED("staff.fly.changed"),
    /** The player cannot fly. */
    FLY_NOT_ALLOWED("staff.fly.not-allowed"),
    /** The item has a new name. */
    RENAME_DONE("staff.rename.done"),
    /** The item has its original name again. */
    RENAME_RESET("staff.rename.reset"),
    /** There is no item to rename. */
    RENAME_EMPTY_HAND("staff.rename.empty-hand"),
    /** The items are grouped. */
    STACK_DONE("staff.stack.done"),
    /** There is nothing to group. */
    STACK_NOTHING("staff.stack.nothing");

    private final String m_path;

    HubMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
