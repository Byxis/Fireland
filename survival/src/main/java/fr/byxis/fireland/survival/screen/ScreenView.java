package fr.byxis.fireland.survival.screen;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.key.Key;

/**
 * What acts on the view of one player, without Paper. The time is counted in ticks by the caller.
 */
final class ScreenView
{
    /** The smoke stays this long after the last breath, which is taken every second. */
    static final int BREATH_TICKS = 30;
    /** The shortest time between two veils, so that several explosions never make the screen blink. */
    static final int SHOCK_TICKS = 80;
    /** The hits of this time count as one wound, so that a burst of small bullets bleeds. */
    static final int WOUND_TICKS = 20;

    private static final int FAINT_TICKS = 10;
    private static final int SMOKE_TICKS = 8;
    private static final Key FAINT_SMOKE = ScreenAnimation.image("spores_0");
    private static final List<Key> SMOKE = List.of(ScreenAnimation.image("spores_1"), ScreenAnimation.image("spores_2"),
            ScreenAnimation.image("spores_3"), ScreenAnimation.image("spores_4"));

    private final Deque<Hit> m_hits = new ArrayDeque<>();
    private Running m_wound;
    private Running m_shock;
    private long m_smokeStart;
    private long m_smokeEnd = Long.MIN_VALUE;

    /**
     * Get the images of the smoke.
     *
     * @return the faint one, then the ones that follow each other
     */
    static List<Key> smokeImages()
    {
        return List.of(FAINT_SMOKE, SMOKE.get(0), SMOKE.get(1), SMOKE.get(2), SMOKE.get(3));
    }

    /**
     * Remember a hit.
     *
     * @param _damage what it took
     * @param _now    the time
     * @return what the hits of the last second took together
     */
    double hit(double _damage, long _now)
    {
        m_hits.removeIf(hit -> !hit.isRecent(_now));
        m_hits.add(new Hit(_damage, _now));
        return m_hits.stream().mapToDouble(Hit::damage).sum();
    }

    /**
     * Put blood on the screen. A light wound does not hide the blood of a heavy one.
     *
     * @param _isHeavy whether the wound is a heavy one
     * @param _now     the time
     */
    void wound(boolean _isHeavy, long _now)
    {
        if (_isHeavy || m_wound == null || m_wound.animation() != ScreenAnimation.HEAVY_WOUND || m_wound.at(_now).isEmpty())
        {
            m_wound = new Running(_isHeavy ? ScreenAnimation.HEAVY_WOUND : ScreenAnimation.LIGHT_WOUND, _now);
        }
    }

    /**
     * Start the veil of an explosion, unless the last one is too recent.
     *
     * @param _isHeavy whether the explosion is very close
     * @param _now     the time
     * @return whether it started
     */
    boolean shock(boolean _isHeavy, long _now)
    {
        if (m_shock != null && _now - m_shock.start() < SHOCK_TICKS)
        {
            return false;
        }
        m_shock = new Running(_isHeavy ? ScreenAnimation.HEAVY_SHOCK : ScreenAnimation.LIGHT_SHOCK, _now);
        return true;
    }

    /**
     * Show the smoke of the spores until the next breath.
     *
     * @param _now the time
     */
    void breatheSpores(long _now)
    {
        if (_now >= m_smokeEnd)
        {
            m_smokeStart = _now;
        }
        m_smokeEnd = _now + BREATH_TICKS;
    }

    /**
     * Find the image of a layer. The blood hides the smoke.
     *
     * @param _layer the layer
     * @param _now   the time
     * @return the texture, or empty for nothing
     */
    Optional<Key> imageOf(ScreenLayer _layer, long _now)
    {
        return switch (_layer)
        {
            case FRONT -> imageOf(m_shock, _now);
            case BACK -> imageOf(m_wound, _now).or(() -> smokeAt(_now));
        };
    }

    /**
     * Tell if nothing acts on the view any more.
     *
     * @param _now the time
     * @return true when this view can be forgotten
     */
    boolean isOver(long _now)
    {
        return (m_shock == null || _now - m_shock.start() >= SHOCK_TICKS) && imageOf(ScreenLayer.BACK, _now).isEmpty()
                && m_hits.stream().noneMatch(hit -> hit.isRecent(_now));
    }

    private static Optional<Key> imageOf(Running _effect, long _now)
    {
        return Optional.ofNullable(_effect).flatMap(effect -> effect.at(_now));
    }

    private Optional<Key> smokeAt(long _now)
    {
        if (_now >= m_smokeEnd)
        {
            return Optional.empty();
        }
        long age = _now - m_smokeStart;
        boolean isFaint = age < FAINT_TICKS || m_smokeEnd - _now <= FAINT_TICKS;
        return Optional.of(isFaint ? FAINT_SMOKE : SMOKE.get((int) (age / SMOKE_TICKS % SMOKE.size())));
    }

    private record Hit(double damage, long tick)
    {
        private boolean isRecent(long _now)
        {
            return _now - tick < WOUND_TICKS;
        }
    }

    private record Running(ScreenAnimation animation, long start)
    {
        private Optional<Key> at(long _now)
        {
            return animation.imageAt(_now - start);
        }
    }
}
