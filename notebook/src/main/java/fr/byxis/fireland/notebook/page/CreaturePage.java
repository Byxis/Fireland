package fr.byxis.fireland.notebook.page;

import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.notebook.player.Progress;
import java.util.List;
import java.util.Optional;

/**
 * A creature. Each threshold writes a remark.
 * <p>
 * A boss has a nest: it counts for each member of the group at the victory, not for the one who hits last.
 *
 * @param name       the name in the files
 * @param creature   the name in MythicMobs
 * @param thresholds the numbers of kills, from the smallest
 * @param nest       the nest that a boss guards, by the name of its file
 * @param sketch     the name of its drawing, if it has one
 */
public record CreaturePage(String name, String creature, List<Integer> thresholds, Optional<String> nest,
        Optional<String> sketch) implements Page
{
    /**
     * Copy the thresholds, so nothing can change them.
     */
    public CreaturePage
    {
        thresholds = List.copyOf(thresholds);
    }

    @Override
    public int total()
    {
        return thresholds.size();
    }

    @Override
    public int written(Progress _progress)
    {
        int kills = _progress.killsOf(creature);
        return (int) thresholds.stream().filter(threshold -> kills >= threshold).count();
    }

    @Override
    public boolean uses(Fact _fact)
    {
        return _fact.kind() == Fact.Kind.CREATURE && _fact.name().equals(creature);
    }
}
