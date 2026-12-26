package fr.byxis.fireland.survival.infection;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.effect.BodyEffect;
import fr.byxis.fireland.survival.effect.Mortals;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.ObjDoubleConsumer;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Make the infected players suffer every five seconds, kill them at the end, and show who is vaccinated. Run it on the main thread.
 */
public class InfectionTask
{
    /** How often the task runs. */
    public static final long PERIOD_TICKS = 100;

    private static final int EFFECT_TICKS = 240;
    private static final String COUGH_SOUND = "minecraft:entity.player.sick";

    private final Infections m_infections;
    private final InfectionRules m_rules;
    private final InfectionSettings m_settings;
    private final Messages m_messages;
    private final InstantSource m_clock;
    private final ObjDoubleConsumer<Player> m_redScreen;
    private final Map<String, PotionEffectType> m_effects = new HashMap<>();
    private final Map<UUID, Moment> m_lastMoments = new HashMap<>();

    /**
     * Create the task.
     *
     * @param _infections the infected players
     * @param _rules      the rules
     * @param _settings   the values of the file
     * @param _messages   the texts
     * @param _clock      the current time
     * @param _redScreen  reddens the border of the screen of a player, from 0 to 1
     * @throws IllegalStateException if the game does not have an effect of the file
     */
    public InfectionTask(Infections _infections, InfectionRules _rules, InfectionSettings _settings, Messages _messages,
                         InstantSource _clock, ObjDoubleConsumer<Player> _redScreen)
    {
        this.m_infections = _infections;
        this.m_rules = _rules;
        this.m_settings = _settings;
        this.m_messages = _messages;
        this.m_clock = _clock;
        this.m_redScreen = _redScreen;
        _settings.kinds().values().stream().flatMap(kind -> kind.effects().keySet().stream())
                .forEach(name -> m_effects.put(name, findEffect(name)));
    }

    private static PotionEffectType findEffect(String _name)
    {
        PotionEffectType effect = Registry.MOB_EFFECT.get(NamespacedKey.minecraft(_name));
        if (effect == null)
        {
            throw new IllegalStateException("infections.yml: the game has no effect " + _name);
        }
        return effect;
    }

    /**
     * Run once for every connected player. The staff in creative or spectator mode is left out.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        Instant now = m_clock.instant();
        Map<UUID, Moment> moments = new HashMap<>();
        for (Player player : _players)
        {
            if (!Mortals.isMortal(player) || player.isDead())
            {
                continue;
            }
            Infection infection = m_infections.find(player.getUniqueId()).orElse(null);
            BodyEffect.INFECTION.display(player, infection != null);
            m_infections.showImmunity(player);
            if (infection == null)
            {
                continue;
            }
            Moment moment = new Moment(infection.kind(), m_rules.elapsed(infection, now).toMinutes());
            moments.put(player.getUniqueId(), moment);
            if (m_rules.isOver(infection, now))
            {
                m_messages.info(player, SurvivalMessage.INFECTION_FATAL);
                m_infections.kill(player);
            }
            else
            {
                suffer(player, moment, m_rules.progress(infection, now));
            }
        }
        m_lastMoments.clear();
        m_lastMoments.putAll(moments);
    }

    private void suffer(Player _player, Moment _moment, double _progress)
    {
        KindSettings settings = m_settings.of(_moment.kind());
        if (!_moment.equals(m_lastMoments.get(_player.getUniqueId())))
        {
            InfectionWarning.at(_moment.kind(), _moment.minute()).ifPresent(warning -> m_messages.info(_player, warning));
        }
        settings.effectsAt(_moment.minute()).forEach((name, level) -> _player.addPotionEffect(
                new PotionEffect(m_effects.get(name), EFFECT_TICKS, level - 1, false, false)));
        m_redScreen.accept(_player, 0.5 + 0.5 * _progress);
        if (m_rules.isCoughing(_progress))
        {
            _player.getWorld().playSound(_player.getLocation(), COUGH_SOUND, SoundCategory.PLAYERS,
                    (float) (0.3 + 0.7 * _progress), 1);
        }
        if (_player.getHealth() > settings.damage())
        {
            _player.damage(settings.damage());
        }
    }

    /**
     * A moment of an infection, which has at most one warning.
     *
     * @param kind   the infection
     * @param minute the number of minutes since its start
     */
    private record Moment(InfectionKind kind, long minute)
    {
    }
}
