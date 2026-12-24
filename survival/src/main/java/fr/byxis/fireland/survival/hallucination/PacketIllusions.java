package fr.byxis.fireland.survival.hallucination;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.PacketContainer;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.SoundGroup;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

/**
 * Send the illusions to the game of one player. The creature never enters the world, so it stops no shot and no monster.
 */
public class PacketIllusions implements Illusions
{
    private static final double UNDER_FEET = 0.2;
    /** A little louder than a real step, which the other sounds would cover. */
    private static final float STEP_VOLUME = 0.35f;
    private static final float FULL_TURN = 360;
    private static final int ANGLES = 256;

    private final ProtocolManager m_packets = ProtocolLibrary.getProtocolManager();
    private final EntityType m_creature;
    private final String m_growl;

    /**
     * Create the illusions.
     *
     * @param _creature the creature that the players believe to see
     */
    public PacketIllusions(EntityType _creature)
    {
        this.m_creature = _creature;
        this.m_growl = "minecraft:entity." + _creature.getKey().getKey() + ".ambient";
    }

    @Override
    public boolean isInSight(Player _player, Location _place)
    {
        return _player.hasLineOfSight(_place);
    }

    @Override
    public void playStep(Player _player, Location _place)
    {
        SoundGroup ground = _player.getLocation().subtract(0, UNDER_FEET, 0).getBlock().getBlockData().getSoundGroup();
        _player.playSound(_place, ground.getStepSound(), SoundCategory.PLAYERS, STEP_VOLUME, ground.getPitch());
    }

    @Override
    public int show(Player _player, Location _place)
    {
        Entity creature = _place.getWorld().createEntity(_place, m_creature.getEntityClass());
        byte yaw = toAngle(_place.getYaw());
        PacketContainer packet = m_packets.createPacket(PacketType.Play.Server.SPAWN_ENTITY);
        packet.getIntegers().write(0, creature.getEntityId());
        packet.getUUIDs().write(0, creature.getUniqueId());
        packet.getEntityTypeModifier().write(0, m_creature);
        packet.getDoubles().write(0, _place.getX()).write(1, _place.getY()).write(2, _place.getZ());
        packet.getBytes().write(1, yaw).write(2, yaw);
        m_packets.sendServerPacket(_player, packet);
        _player.playSound(_place, m_growl, SoundCategory.HOSTILE, 1, 1);
        return creature.getEntityId();
    }

    @Override
    public void turn(Player _player, int _id, float _yaw)
    {
        PacketContainer packet = m_packets.createPacket(PacketType.Play.Server.ENTITY_HEAD_ROTATION);
        packet.getIntegers().write(0, _id);
        packet.getBytes().write(0, toAngle(_yaw));
        m_packets.sendServerPacket(_player, packet);
    }

    @Override
    public void hide(Player _player, int _id)
    {
        PacketContainer packet = m_packets.createPacket(PacketType.Play.Server.ENTITY_DESTROY);
        packet.getIntLists().write(0, List.of(_id));
        m_packets.sendServerPacket(_player, packet);
    }

    private static byte toAngle(float _degrees)
    {
        return (byte) Math.floor(_degrees * ANGLES / FULL_TURN);
    }
}
