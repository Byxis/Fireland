package fr.byxis.fireland.hub;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.audience.Audience;
import org.mockbukkit.mockbukkit.ServerMock;

/**
 * A server that can send a message to everyone, which MockBukkit does not do yet. This class contains no test.
 */
public class BroadcastServer extends ServerMock
{
    @Override
    public Iterable<? extends Audience> audiences()
    {
        List<Audience> audiences = new ArrayList<>(getOnlinePlayers());
        audiences.add(getConsoleSender());
        return audiences;
    }
}
