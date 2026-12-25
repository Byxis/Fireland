package fr.byxis.fireland.utilities;

import fr.byxis.fireland.Fireland;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * What the shops and the workshop still need until they move to the trade module.
 */
public final class InGameUtilities
{
    private InGameUtilities()
    {
    }

    /**
     * Play a sound of the resource pack to one player.
     *
     * @param _player   the player, or null to do nothing
     * @param _sound    the name of the sound
     * @param _category the volume setting that applies
     * @param _volume   the volume
     * @param _pitch    the pitch
     */
    public static void playPlayerSound(Player _player, String _sound, SoundCategory _category, float _volume, float _pitch)
    {
        if (_player != null)
        {
            _player.playSound(_player.getLocation(), "minecraft:" + _sound, _category, _volume, _pitch);
        }
    }

    /**
     * Play a sound of the game to one player.
     *
     * @param _player   the player, or null to do nothing
     * @param _sound    the sound
     * @param _category the volume setting that applies
     * @param _volume   the volume
     * @param _pitch    the pitch
     */
    public static void playPlayerSound(Player _player, Sound _sound, SoundCategory _category, float _volume, float _pitch)
    {
        if (_player != null)
        {
            _player.playSound(_player.getLocation(), _sound, _category, _volume, _pitch);
        }
    }

    /**
     * Send an error to a player.
     *
     * @param _player the player, or null to do nothing
     * @param _text   the text
     */
    public static void sendPlayerError(Player _player, String _text)
    {
        if (_player != null)
        {
            _player.sendMessage("§6§lFireland§8§l >> §c" + _text);
        }
    }

    /**
     * Write a line in the log.
     *
     * @param _code a number that helps to find where it comes from
     * @param _text the text
     */
    public static void debug(int _code, String _text)
    {
        JavaPlugin.getPlugin(Fireland.class).getLogger().info("Debug " + _code + " >> " + _text);
    }
}
