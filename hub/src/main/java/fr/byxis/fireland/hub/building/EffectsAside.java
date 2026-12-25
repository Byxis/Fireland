package fr.byxis.fireland.hub.building;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * The potion effects of the game that wait for the builders, written on their player. The time of an effect does not pass
 * meanwhile, and an effect of the creative mode never comes into the game.
 */
class EffectsAside
{
    private static final String SPACE = " ";
    private static final int PARTS = 6;

    private final NamespacedKey m_key;
    private final NamespacedKey m_hearts;
    private final Logger m_logger;

    /**
     * Create the access.
     *
     * @param _plugin the plugin that owns the data
     */
    EffectsAside(Plugin _plugin)
    {
        this.m_key = new NamespacedKey(_plugin, "build-effects");
        this.m_hearts = new NamespacedKey(_plugin, "build-absorption");
        this.m_logger = _plugin.getLogger();
    }

    /**
     * Put the effects of a player aside, with their yellow hearts. They have none after that.
     *
     * @param _player the player
     */
    void put(Player _player)
    {
        _player.getPersistentDataContainer().set(m_key, PersistentDataType.LIST.strings(),
                _player.getActivePotionEffects().stream().map(EffectsAside::write).toList());
        _player.getPersistentDataContainer().set(m_hearts, PersistentDataType.DOUBLE, _player.getAbsorptionAmount());
        clear(_player);
    }

    private static void clear(Player _player)
    {
        for (PotionEffect effect : List.copyOf(_player.getActivePotionEffects()))
        {
            _player.removePotionEffect(effect.getType());
        }
        _player.setAbsorptionAmount(0);
    }

    private static String write(PotionEffect _effect)
    {
        return String.join(SPACE, _effect.getType().getKey().toString(), Integer.toString(_effect.getDuration()),
                Integer.toString(_effect.getAmplifier()), Boolean.toString(_effect.isAmbient()),
                Boolean.toString(_effect.hasParticles()), Boolean.toString(_effect.hasIcon()));
    }

    /**
     * Replace the effects of a player with the ones that wait.
     *
     * @param _player the player
     */
    void giveBack(Player _player)
    {
        clear(_player);
        List<String> waiting = _player.getPersistentDataContainer()
                .getOrDefault(m_key, PersistentDataType.LIST.strings(), List.of());
        for (PotionEffect effect : read(_player, waiting))
        {
            _player.addPotionEffect(effect);
        }
        _player.setAbsorptionAmount(_player.getPersistentDataContainer().getOrDefault(m_hearts, PersistentDataType.DOUBLE, 0.0));
        _player.getPersistentDataContainer().remove(m_key);
        _player.getPersistentDataContainer().remove(m_hearts);
    }

    private List<PotionEffect> read(Player _player, List<String> _waiting)
    {
        List<PotionEffect> effects = new ArrayList<>();
        for (String line : _waiting)
        {
            String[] parts = line.split(SPACE);
            NamespacedKey key = NamespacedKey.fromString(parts[0]);
            PotionEffectType type = key == null ? null : Registry.MOB_EFFECT.get(key);
            if (type == null || parts.length != PARTS)
            {
                m_logger.log(Level.WARNING, "The effect {0} of {1} cannot be read", new Object[] {line, _player.getName()});
                continue;
            }
            effects.add(new PotionEffect(type, Integer.parseInt(parts[1]), Integer.parseInt(parts[2]),
                    Boolean.parseBoolean(parts[3]), Boolean.parseBoolean(parts[4]), Boolean.parseBoolean(parts[5])));
        }
        return effects;
    }
}
