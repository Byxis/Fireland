package fr.byxis.fireland.nest.wave;

/**
 * One wave of one nest. Two nests can have a wave with the same name.
 *
 * @param nest the identifier of the nest
 * @param wave the name of the wave
 */
public record WaveId(String nest, String wave)
{
    @Override
    public String toString()
    {
        return nest + "/" + wave;
    }
}
