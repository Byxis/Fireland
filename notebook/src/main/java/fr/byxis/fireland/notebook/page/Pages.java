package fr.byxis.fireland.notebook.page;

import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.notebook.player.Progress;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Every page of the notebook, in the order of the summary.
 *
 * @param all the pages
 */
public record Pages(List<Page> all)
{
    /**
     * Copy the pages, so nothing can change them.
     */
    public Pages
    {
        all = List.copyOf(all);
    }

    /**
     * Get the pages of one kind.
     *
     * @param _kind the kind
     * @param <T>   the kind
     * @return the pages, in the order of the file
     */
    public <T extends Page> List<T> of(Class<T> _kind)
    {
        return all.stream().filter(_kind::isInstance).map(_kind::cast).toList();
    }

    /**
     * Get every note that a page waits for.
     *
     * @return the names, without the same one twice
     */
    public List<String> notes()
    {
        return of(PlacePage.class).stream().flatMap(page -> page.notes().stream()).distinct().toList();
    }

    /**
     * Get what a player who kills a creature has to remember.
     *
     * @param _creature the name in MythicMobs
     * @return the kill, or empty for a boss, which only counts at the victory in its nest
     */
    public Optional<Fact> killFact(String _creature)
    {
        boolean isBoss = of(CreaturePage.class).stream()
                .anyMatch(page -> page.nest().isPresent() && page.creature().equals(_creature));
        return isBoss ? Optional.empty() : Optional.of(new Fact(Fact.Kind.CREATURE, _creature));
    }

    /**
     * Get what a member of a group that wins a nest has to remember.
     *
     * @param _nest the name of the file of the nest
     * @return the victory, then a kill of each boss of the nest
     */
    public List<Fact> victoryFacts(String _nest)
    {
        Stream<Fact> bosses = of(CreaturePage.class).stream()
                .filter(page -> page.nest().filter(_nest::equals).isPresent())
                .map(page -> new Fact(Fact.Kind.CREATURE, page.creature()));
        return Stream.concat(Stream.of(new Fact(Fact.Kind.NEST, _nest)), bosses).toList();
    }

    /**
     * Tell whether a fact has to be kept. The creatures and the notes always are, so a page added later is already filled.
     *
     * @param _fact the fact
     * @return false if nothing in the notebook can come from it
     */
    public boolean isUseful(Fact _fact)
    {
        return _fact.kind() == Fact.Kind.CREATURE || _fact.kind() == Fact.Kind.NOTE
                || all.stream().anyMatch(page -> page.uses(_fact));
    }

    /**
     * Find what is new in a notebook.
     *
     * @param _before what the player had done
     * @param _after  what the player has done now
     * @return the changed pages, in the order of the summary
     */
    public List<PageChange> changes(Progress _before, Progress _after)
    {
        return all.stream().flatMap(page -> change(page, page.written(_before), page.written(_after))).toList();
    }

    private static Stream<PageChange> change(Page _page, int _before, int _after)
    {
        if (_after <= _before)
        {
            return Stream.empty();
        }
        if (_after == _page.total() && _page.total() > 1)
        {
            return Stream.of(new PageChange(_page, PageChange.Kind.COMPLETED));
        }
        return Stream.of(new PageChange(_page,
                _before == 0 ? PageChange.Kind.DISCOVERED : PageChange.Kind.FILLED));
    }
}
