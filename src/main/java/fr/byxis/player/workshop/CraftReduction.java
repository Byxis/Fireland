package fr.byxis.player.workshop;

import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * How much faster the ranks craft.
 */
public final class CraftReduction
{
    private static final String PERMISSION = "fireland.workshop.reduction.";
    private static final int[] PERCENTS = {50, 30, 20};

    private CraftReduction()
    {
    }

    /**
     * Find the best reduction of a player.
     *
     * @param _permissions tells if the player has a permission
     * @return the percent of the time that is removed, 0 without a rank
     */
    public static int percent(Predicate<String> _permissions)
    {
        return IntStream.of(PERCENTS).filter(percent -> _permissions.test(PERMISSION + percent)).findFirst().orElse(0);
    }
}
