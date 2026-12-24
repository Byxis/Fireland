package fr.byxis.fireland.world.ambience;

/**
 * When the ambient sound is played.
 *
 * @param sound         the name of the sound
 * @param periodSeconds the time between two draws
 * @param dayChance     the chances to hear it by day, out of 100
 * @param nightChance   the chances to hear it by night, out of 100
 */
public record AmbientSoundSettings(String sound, int periodSeconds, int dayChance, int nightChance)
{
}
