package fr.byxis.fireland.survival.screen;

import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.entity.Player;

/**
 * The smoke of the spores, the blood of a wound and the shock of an explosion, on the screen of the player who suffers them. Use it
 * on the main thread. A player who did not load the resource pack sees nothing, because the game would fill the screen with its
 * missing image.
 */
public class ScreenEffects
{
    /** How often the task runs. */
    public static final long PERIOD_TICKS = 2;

    private static final Sound RINGING = Sound.sound(Key.key("fireland", "ear_ringing"), Sound.Source.PLAYER, 1, 1);

    private final Screen m_screen;
    private final Predicate<Player> m_hasImages;
    private final ScreenSettings m_settings;
    private final Map<UUID, ScreenView> m_views = new HashMap<>();
    private final Map<UUID, Map<ScreenLayer, Key>> m_shown = new HashMap<>();
    private long m_now;

    /**
     * Create the service.
     *
     * @param _screen    draws the images
     * @param _hasImages tells if a player loaded the resource pack, which holds the images
     * @param _settings  the damage that starts the effects
     */
    public ScreenEffects(Screen _screen, Predicate<Player> _hasImages, ScreenSettings _settings)
    {
        this.m_screen = _screen;
        this.m_hasImages = _hasImages;
        this.m_settings = _settings;
    }

    /**
     * Put blood on the screen for three seconds, if the hits of the last second took enough together.
     *
     * @param _player who is wounded
     * @param _damage what this hit took
     */
    public void wound(Player _player, double _damage)
    {
        if (!m_hasImages.test(_player))
        {
            return;
        }
        ScreenView view = viewOf(_player);
        double lost = view.hit(_damage, m_now);
        if (lost >= m_settings.lightWound())
        {
            view.wound(lost >= m_settings.heavyWound(), m_now);
            draw(_player);
        }
    }

    /**
     * Cover the screen with a white veil that breaks up, and make the ears ring. Nothing happens within four seconds of the last
     * one.
     *
     * @param _player who is next to the explosion
     * @param _damage what the explosion took
     */
    public void shock(Player _player, double _damage)
    {
        if (_damage >= m_settings.lightShock() && m_hasImages.test(_player)
                && viewOf(_player).shock(_damage >= m_settings.heavyShock(), m_now))
        {
            draw(_player);
            _player.playSound(RINGING, Sound.Emitter.self());
        }
    }

    /**
     * Show the smoke of the spores. Call it every second while the player breathes them.
     *
     * @param _player who breathes the spores
     */
    public void breatheSpores(Player _player)
    {
        if (m_hasImages.test(_player))
        {
            viewOf(_player).breatheSpores(m_now);
            draw(_player);
        }
    }

    /**
     * Clear the screen at once.
     *
     * @param _player who comes back to life, changes world or leaves
     */
    public void clear(Player _player)
    {
        m_views.remove(_player.getUniqueId());
        draw(_player);
        m_shown.remove(_player.getUniqueId());
    }

    /**
     * Move every effect forward.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        m_now += PERIOD_TICKS;
        for (Player player : _players)
        {
            ScreenView view = m_views.get(player.getUniqueId());
            if (view != null)
            {
                draw(player);
                if (view.isOver(m_now))
                {
                    m_views.remove(player.getUniqueId());
                }
            }
        }
    }

    private ScreenView viewOf(Player _player)
    {
        return m_views.computeIfAbsent(_player.getUniqueId(), id -> new ScreenView());
    }

    private void draw(Player _player)
    {
        Optional<ScreenView> view = Optional.ofNullable(m_views.get(_player.getUniqueId()));
        Map<ScreenLayer, Key> shown = m_shown.computeIfAbsent(_player.getUniqueId(), id -> new EnumMap<>(ScreenLayer.class));
        for (ScreenLayer layer : ScreenLayer.values())
        {
            Optional<Key> image = view.flatMap(present -> present.imageOf(layer, m_now));
            if (!image.equals(Optional.ofNullable(shown.get(layer))))
            {
                m_screen.show(_player, layer, image);
                image.ifPresentOrElse(present -> shown.put(layer, present), () -> shown.remove(layer));
            }
        }
    }
}
