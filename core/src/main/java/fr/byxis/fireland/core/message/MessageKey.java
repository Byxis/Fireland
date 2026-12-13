package fr.byxis.fireland.core.message;

/**
 * The key of a text shown to players. Each module lists its own keys in an enum.
 */
public interface MessageKey
{
    /**
     * Get the place of the text in the message files.
     *
     * @return the path, for example {@code discord.invitation}
     */
    String path();
}
