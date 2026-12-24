package fr.byxis.fireland.faction.bunker;

/**
 * What a level of a bunker asks and allows.
 *
 * @param number       the level, from 1
 * @param factionLevel the level that the faction needs
 * @param money        what the treasury pays, which is the maximum that it holds at this level of the faction
 * @param tokens       what the leader pays
 * @param chests       how many chests can be opened
 */
public record BunkerLevel(int number, int factionLevel, int money, int tokens, int chests)
{
}
