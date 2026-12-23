package fr.byxis.fireland.faction;

/**
 * What a level allows.
 *
 * @param members how many players the faction can have
 * @param money   how much the treasury can hold, which is also the price of the next level
 */
public record FactionLevel(int members, int money)
{
    /**
     * Get the price of another name.
     *
     * @return half of the money that the treasury can hold
     */
    public int renamePrice()
    {
        return money / 2;
    }
}
