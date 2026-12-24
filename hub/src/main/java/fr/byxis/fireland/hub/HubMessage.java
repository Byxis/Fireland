package fr.byxis.fireland.hub;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the hub module.
 */
public enum HubMessage implements MessageKey
{
    /** The server restarts in some time. */
    RESTART_ANNOUNCED("restart.announced"),
    /** The title of the bar that shows the time left. */
    RESTART_BAR("restart.bar"),
    /** The planned restart is cancelled. */
    RESTART_CANCELLED("restart.cancelled"),
    /** There is no restart to cancel. */
    RESTART_NOT_PLANNED("restart.not-planned"),
    /** Why the players are disconnected at the end. */
    RESTART_KICK("restart.kick");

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
