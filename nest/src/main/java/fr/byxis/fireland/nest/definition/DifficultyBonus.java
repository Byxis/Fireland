package fr.byxis.fireland.nest.definition;

/**
 * What a difficulty adds to the rewards.
 *
 * @param lootPoints the points of chance added to each item of the chests
 * @param tokens     the tokens added to those of the nest
 */
public record DifficultyBonus(double lootPoints, int tokens)
{
}
