package fr.byxis.fireland.progression.nation;

/**
 * The nation of a player and what they did for it. The rank comes from the kills, see {@link NationRules}.
 *
 * @param nation the side of the player
 * @param kills  the kills that count for the rank, since the last choice
 * @param right  whether the player can choose a nation now
 */
public record Allegiance(Nation nation, int kills, ChoiceRight right)
{
    /** A player who never chose. */
    public static final Allegiance START = new Allegiance(Nation.NEUTRAL, 0, ChoiceRight.FIRST);

    /**
     * Count a kill, if it is an enemy of the nation.
     *
     * @param _enemy who died
     * @return the new allegiance
     */
    public Allegiance kill(Enemy _enemy)
    {
        return nation.enemy().filter(_enemy::equals).isPresent() ? new Allegiance(nation, kills + 1, right) : this;
    }

    /**
     * Tell if the player can choose a nation now.
     *
     * @param _nation the chosen nation
     * @return whether the choice is allowed
     */
    public boolean canChoose(Nation _nation)
    {
        return switch (right)
        {
            case NONE -> false;
            case FIRST -> true;
            case BOUGHT -> _nation != nation;
        };
    }

    /**
     * Choose a nation. The right is used, and the rank goes back to zero.
     *
     * @param _nation the chosen nation
     * @return the new allegiance
     * @throws IllegalStateException if the choice is not allowed
     */
    public Allegiance choose(Nation _nation)
    {
        if (!canChoose(_nation))
        {
            throw new IllegalStateException("Cannot go from " + nation + " to " + _nation + " with the right " + right);
        }
        return new Allegiance(_nation, 0, ChoiceRight.NONE);
    }

    /**
     * Give the right to choose to a player who paid, or to whom the staff offers it.
     *
     * @return the new allegiance
     * @throws IllegalStateException if the player already has the right
     */
    public Allegiance buyChoice()
    {
        if (right != ChoiceRight.NONE)
        {
            throw new IllegalStateException("The player already has the right " + right);
        }
        return new Allegiance(nation, kills, ChoiceRight.BOUGHT);
    }
}
