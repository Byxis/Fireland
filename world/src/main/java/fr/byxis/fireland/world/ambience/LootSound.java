package fr.byxis.fireland.world.ambience;

/**
 * The sound of a block used as a container.
 *
 * @param sound the name of the sound
 * @param pitch its pitch, from 0.5 to 2
 */
public record LootSound(String sound, float pitch)
{
}
