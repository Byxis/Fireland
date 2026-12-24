package fr.byxis.fireland.survival.backpack;

import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * The sounds of a backpack, heard by the players around.
 */
enum BackpackSound
{
    /** The backpack opens. */
    OPEN("minecraft:gun.hud.bag_open", 1),
    /** The backpack closes. */
    CLOSE("minecraft:item.armor.equip_leather", 0);

    private static final float VOLUME = 0.5f;

    private final String m_sound;
    private final float m_pitch;

    BackpackSound(String _sound, float _pitch)
    {
        this.m_sound = _sound;
        this.m_pitch = _pitch;
    }

    void play(Player _player)
    {
        _player.getWorld().playSound(_player.getLocation(), m_sound, SoundCategory.PLAYERS, VOLUME, m_pitch);
    }
}
