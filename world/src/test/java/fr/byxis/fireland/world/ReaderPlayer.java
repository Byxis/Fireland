package fr.byxis.fireland.world;

import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.pointer.Pointers;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * A player who gives their identifier and the language of their game to the messages, like on a real server.
 * This class contains no test.
 */
public class ReaderPlayer extends PlayerMock
{
    /**
     * Create the player.
     *
     * @param _server the server
     */
    public ReaderPlayer(ServerMock _server)
    {
        super(_server, "Anna");
    }

    @Override
    public Pointers pointers()
    {
        return Pointers.builder().withStatic(Identity.UUID, getUniqueId()).withStatic(Identity.LOCALE, locale()).build();
    }
}
