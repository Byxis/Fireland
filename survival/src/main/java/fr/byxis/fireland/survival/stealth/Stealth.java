package fr.byxis.fireland.survival.stealth;

/**
 * How well a player is hidden.
 *
 * @param score         from 0, visible from far away, to {@link #MAXIMUM}
 * @param hasFired      whether they fired just before, so every monster notices them
 * @param isCamouflaged whether they wear at least one piece of camouflage that is in season
 * @param hasLamp       whether they hold a lamp that is on
 */
public record Stealth(double score, boolean hasFired, boolean isCamouflaged, boolean hasLamp)
{
    /** The score of a player whom no monster notices without seeing them. */
    public static final double MAXIMUM = 100;
}
