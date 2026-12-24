package fr.byxis.fireland.survival.screen;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.kyori.adventure.key.Key;

/**
 * An effect that fades by itself, image after image. The images are in the resource pack.
 */
enum ScreenAnimation
{
    LIGHT_WOUND("blood_light_", 0, 3, 16),
    HEAVY_WOUND("blood_heavy_", 0, 3, 16),
    LIGHT_SHOCK("flash_", 3, 7, 4),
    HEAVY_SHOCK("flash_", 0, 7, 4);

    private final List<Key> m_images;
    private final int m_ticksPerImage;

    ScreenAnimation(String _name, int _first, int _last, int _ticksPerImage)
    {
        this.m_images = IntStream.rangeClosed(_first, _last).mapToObj(index -> image(_name + index)).toList();
        this.m_ticksPerImage = _ticksPerImage;
    }

    /**
     * Name an image of the resource pack.
     *
     * @param _name the name of the file, without its extension
     * @return the texture
     */
    static Key image(String _name)
    {
        return Key.key("fireland", "misc/" + _name);
    }

    /**
     * Get every image, in the order in which they are shown.
     *
     * @return the textures
     */
    List<Key> images()
    {
        return m_images;
    }

    /**
     * Find the image to show.
     *
     * @param _age the ticks since the start
     * @return the texture, or empty when the effect is over
     */
    Optional<Key> imageAt(long _age)
    {
        long index = _age / m_ticksPerImage;
        return index < m_images.size() ? Optional.of(m_images.get((int) index)) : Optional.empty();
    }
}
