package fr.byxis.fireland.notebook.listener;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

/**
 * Closes the panel of the recipes on the screen of a player. Paper has no method for it, so it sends a packet of the game.
 */
public class RecipePanel implements Consumer<Player>
{
    private final ProtocolManager m_packets = ProtocolLibrary.getProtocolManager();

    /**
     * Close the panel. An empty packet means that every panel is closed.
     *
     * @param _player the player
     */
    @Override
    public void accept(Player _player)
    {
        m_packets.sendServerPacket(_player, m_packets.createPacket(PacketType.Play.Server.RECIPE_BOOK_SETTINGS));
    }
}
