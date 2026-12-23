package fr.byxis.fireland.common;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts that several modules share.
 */
public enum CommonMessage implements MessageKey
{
    /** Nobody with this name ever joined. */
    UNKNOWN_PLAYER("command.unknown-player"),
    /** The player must be connected. */
    NOT_CONNECTED("command.not-connected"),
    /** The console cannot use this command. */
    PLAYERS_ONLY("command.players-only"),
    /** Nothing can hurt the player for some seconds. */
    PROTECTION_STARTED("protection.started"),
    /** The protection ends soon. */
    PROTECTION_REMINDER("protection.reminder"),
    /** The player can be hurt again. */
    PROTECTION_ENDED("protection.ended");

    private final String m_path;

    CommonMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
