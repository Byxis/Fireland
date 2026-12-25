package fr.byxis.fireland.survival.vitals;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketContainer;
import org.bukkit.Location;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Player;

/**
 * Redden the edge of the screen of a player. The game does it near the border of the world, so this tells the game of the
 * player that the border is near. The real border never changes.
 */
public final class RedScreen
{
    private RedScreen()
    {
    }

    /**
     * Redden a screen until the next call, or until the player changes world.
     *
     * @param _player  the player
     * @param _redness from 0, nothing, to 1
     */
    public static void show(Player _player, double _redness)
    {
        PacketContainer packet = ProtocolLibrary.getProtocolManager()
                .createPacket(PacketType.Play.Server.SET_BORDER_WARNING_DISTANCE);
        packet.getIntegers().write(0, warningDistance(distanceToBorder(_player.getLocation()), _redness));
        ProtocolLibrary.getProtocolManager().sendServerPacket(_player, packet);
    }

    /**
     * Get how far the nearest side of the border is.
     *
     * @param _place where the player is
     * @return the distance in blocks, at least 1, also outside
     */
    static double distanceToBorder(Location _place)
    {
        WorldBorder border = _place.getWorld().getWorldBorder();
        double fromCenter = Math.max(Math.abs(_place.getX() - border.getCenter().getX()),
                Math.abs(_place.getZ() - border.getCenter().getZ()));
        return Math.max(1, border.getSize() / 2 - fromCenter);
    }

    /**
     * Get the distance from which the game must warn the player. The screen is as red as the part of this distance that the
     * player has already crossed.
     *
     * @param _toBorder the distance to the border
     * @param _redness  from 0 to 1
     * @return the distance in blocks, or 0 to show nothing
     */
    static int warningDistance(double _toBorder, double _redness)
    {
        return _redness <= 0 ? 0 : (int) (_toBorder / (1 - Math.min(1, _redness)));
    }
}
