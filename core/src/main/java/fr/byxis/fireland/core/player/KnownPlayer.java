package fr.byxis.fireland.core.player;

import java.util.UUID;

/**
 * A player who joined the server at least once.
 *
 * @param uuid the identifier, which never changes
 * @param name the name the player had at the last connection
 */
public record KnownPlayer(UUID uuid, String name)
{
}
