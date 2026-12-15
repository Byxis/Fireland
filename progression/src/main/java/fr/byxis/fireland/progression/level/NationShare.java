package fr.byxis.fireland.progression.level;

/**
 * The part of the points that a member of a nation receives, in percent.
 *
 * @param favored for the favored nation
 * @param other   for the other nation
 */
public record NationShare(int favored, int other)
{
}
