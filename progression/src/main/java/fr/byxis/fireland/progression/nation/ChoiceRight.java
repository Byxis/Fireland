package fr.byxis.fireland.progression.nation;

/**
 * Whether a player can choose a nation now.
 */
public enum ChoiceRight
{
    /** The player has to pay first. */
    NONE,
    /** The first choice of a new player, who can stay neutral. */
    FIRST,
    /** A paid or offered change. It is kept until the player chooses, and it cannot be spent on the same nation. */
    BOUGHT
}
