package fr.byxis.command;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the general commands.
 */
public enum PluginMessage implements MessageKey
{
    /** The link of the Discord server. */
    DISCORD_INVITATION("discord.invitation");

    private final String m_path;

    PluginMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
