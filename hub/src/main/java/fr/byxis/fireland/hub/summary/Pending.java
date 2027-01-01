package fr.byxis.fireland.hub.summary;

/**
 * What waits for a player when they connect.
 *
 * @param readyCrafts  the items of the workshop that they can take
 * @param questsLeft   the quests of today that are not finished
 * @param isBonusReady whether the bonus of the quests can be taken
 * @param bounty       the money offered for their head, 0 without a bounty
 */
public record Pending(int readyCrafts, int questsLeft, boolean isBonusReady, long bounty)
{
}
